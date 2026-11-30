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

function Get-Authorization {
    if (!$script:accessToken -or (Get-Date) -ge $script:tokenExpiry) {
        $credential = Invoke-RestMethod -Uri "$Identity/realms/orders/protocol/openid-connect/token" -Method Post -TimeoutSec 30 -Body @{
            grant_type = 'client_credentials'
            client_id = 'orders-smoke'
            client_secret = $ClientSecret
        }
        $script:accessToken = $credential.access_token
        $script:tokenExpiry = (Get-Date).AddSeconds([Math]::Max(1, $credential.expires_in - 20))
    }
    return @{ Authorization = "Bearer $script:accessToken" }
}

function Call-Api([string]$Path, [string]$Method = 'Get', $Body = $null) {
    $request = @{ Uri = "$Gateway$Path"; Method = $Method; Headers = (Get-Authorization); TimeoutSec = 30 }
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

$null = Wait-Result { Get-Authorization } 'jeton Keycloak' $StartupAttempts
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
    $windows = Call-Api '/analytics/orders'
    foreach ($candidate in $windows) {
        if ($event -ge [DateTimeOffset]$candidate.start -and $event -lt [DateTimeOffset]$candidate.end) {
            return $candidate
        }
    }
} 'fenêtre Kafka Streams'
if ($window.count -lt 1 -or [decimal]$window.total -lt [decimal]45.90 -or
    (([DateTimeOffset]$window.end) - ([DateTimeOffset]$window.start)).TotalSeconds -ne 5) {
    throw 'La fenêtre analytique est incorrecte.'
}
Write-Host ("OK Kafka Streams : {0} commande(s), total {1}, intervalle de 5 s." -f $window.count, $window.total)
