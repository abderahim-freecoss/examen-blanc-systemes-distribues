param(
    [string]$Gateway = 'http://localhost:8080',
    [string]$Identity = 'http://localhost:8180',
    [string]$ClientSecret = 'orders-smoke-local',
    [int]$StartupAttempts = 150
)
$ErrorActionPreference = 'Stop'

function Wait-Result([scriptblock]$Check, [string]$Description, [int]$Attempts = 45) {
    for ($attempt = 0; $attempt -lt $Attempts; $attempt++) {
        try {
            $result = & $Check
            if ($result) { return $result }
        } catch {
            $lastError = $_.Exception.Message
        }
        Start-Sleep -Seconds 2
    }
    throw "Délai dépassé ($Description). $lastError"
}

function Call-Api([string]$Path, [string]$Method = 'Get', $Body = $null) {
    $request = @{ Uri = "$Gateway$Path"; Method = $Method; Headers = $headers }
    if ($null -ne $Body) {
        $request.ContentType = 'application/json; charset=utf-8'
        $request.Body = $Body | ConvertTo-Json -Depth 8 -Compress
    }
    Invoke-RestMethod @request
}

$null = Wait-Result {
    try {
        $null = Invoke-RestMethod -Uri "$Gateway/orders"
        throw 'Le Gateway accepte les appels anonymes.'
    } catch {
        if (!$_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 401) { throw }
        $true
    }
} 'réponse HTTP 401 de la passerelle' $StartupAttempts
Write-Host 'OK OAuth2 : accès anonyme refusé (401).'

$token = Wait-Result {
    Invoke-RestMethod -Uri "$Identity/realms/orders/protocol/openid-connect/token" -Method Post -Body @{
        grant_type = 'client_credentials'
        client_id = 'orders-smoke'
        client_secret = $ClientSecret
    }
} 'jeton Keycloak' $StartupAttempts
$headers = @{ Authorization = "Bearer $($token.access_token)" }
$null = Wait-Result { $null = Call-Api '/customers'; $true } 'customer-service disponible' $StartupAttempts
$null = Wait-Result { $null = Call-Api '/categories'; $true } 'inventory-service disponible' $StartupAttempts
$null = Wait-Result { $null = Call-Api '/orders'; $true } 'order-service disponible' $StartupAttempts
$tag = [guid]::NewGuid().ToString().Substring(0, 8)
$customer = Call-Api '/customers' Post @{
    name = "Client $tag"; address = 'Mohammedia'; email = "$tag@example.test"; phone = '0600000000'
}
$category = Call-Api '/categories' Post @{ name = "Bureau $tag"; description = 'Matériel de bureau' }
$null = Wait-Result { Call-Api "/customers/$($customer.id)" } 'projection client'
$null = Wait-Result { Call-Api "/categories/$($category.id)" } 'projection catégorie'

$product = Call-Api '/products' Post @{
    name = "Cahier $tag"; categoryId = $category.id; price = 25.50; stock = 10; status = 'DISPONIBLE'
}
$null = Wait-Result { Call-Api "/products/$($product.id)" } 'projection produit'
Write-Host 'OK CQRS : client, catégorie et produit projetés.'

$order = Call-Api '/orders' Post @{
    customerId = $customer.id
    deliveryAddress = 'Mohammedia'
    deliveryDate = (Get-Date).AddDays(2).ToString('yyyy-MM-dd')
    lines = @(@{ productId = $product.id; quantity = 2; discountPercent = 10 })
}
$readOrder = Wait-Result { Call-Api "/orders/$($order.id)" } 'projection commande'
if ([decimal]$readOrder.total -ne [decimal]45.90 -or $readOrder.status -ne 'CREEE') {
    throw 'La remise ou le statut initial est incorrect.'
}
$null = Call-Api "/orders/$($order.id)/status" Put @{ status = 'ACTIVEE' }
$null = Wait-Result { (Call-Api "/orders/$($order.id)").status -eq 'ACTIVEE' } 'projection statut'
Write-Host 'OK Commandes : remise calculée et activation projetée.'

$event = [DateTimeOffset]$readOrder.orderedAt
$window = Wait-Result {
    Call-Api '/analytics/orders' | Where-Object {
        $event -ge [DateTimeOffset]$_.start -and $event -lt [DateTimeOffset]$_.end
    } | Select-Object -First 1
} 'fenêtre Kafka Streams'
if ($window.count -lt 1 -or [decimal]$window.total -lt [decimal]45.90 -or
    (([DateTimeOffset]$window.end) - ([DateTimeOffset]$window.start)).TotalSeconds -ne 5) {
    throw 'La fenêtre analytique est incorrecte.'
}
Write-Host ("OK Kafka Streams : {0} commande(s), total {1}, intervalle de 5 s." -f $window.count, $window.total)
