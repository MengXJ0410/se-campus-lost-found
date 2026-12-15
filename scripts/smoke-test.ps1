param(
    [string]$BaseUrl = "http://localhost:8080/api"
)

# End-to-end API smoke test (system test) against a running backend.
# Uses seed accounts admin / Admin@123 and demo / User@123.
# NOTE: keep this file ASCII-only so Windows PowerShell 5.1 parses it without a BOM.
# It creates a temporary smoke user, orders and one station; reset the business DB after running if needed.

$ErrorActionPreference = "Stop"
$script:passed = 0
$script:failed = 0

function Check {
    param([bool]$Condition, [string]$Name)
    if ($Condition) {
        $script:passed++
        Write-Host "[PASS] $Name"
    } else {
        $script:failed++
        Write-Host "[FAIL] $Name"
    }
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Token = "",
        $Body = $null
    )
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $uri = $BaseUrl + $Path
    try {
        $request = @{
            Uri             = $uri
            Method          = $Method
            Headers         = $headers
            UseBasicParsing = $true
            TimeoutSec      = 20
        }
        if ($null -ne $Body) {
            $json = $Body | ConvertTo-Json -Depth 10 -Compress
            $request["ContentType"] = "application/json; charset=utf-8"
            $request["Body"] = [System.Text.Encoding]::UTF8.GetBytes($json)
        }
        $response = Invoke-WebRequest @request
        $parsed = $null
        if ($response.Content) {
            try { $parsed = $response.Content | ConvertFrom-Json } catch { $parsed = $null }
        }
        return [pscustomobject]@{ Status = [int]$response.StatusCode; Body = $parsed }
    } catch {
        $webResponse = $_.Exception.Response
        if ($null -eq $webResponse) { throw }
        $statusCode = [int]$webResponse.StatusCode
        $stream = $webResponse.GetResponseStream()
        $reader = New-Object System.IO.StreamReader($stream, [System.Text.Encoding]::UTF8)
        $text = $reader.ReadToEnd()
        $reader.Close()
        $parsed = $null
        try { $parsed = $text | ConvertFrom-Json } catch { $parsed = $null }
        return [pscustomobject]@{ Status = $statusCode; Body = $parsed }
    }
}

function Get-InventoryStock {
    param([long]$ScheduleId, [long]$InventoryId)
    $detail = Invoke-Api -Method GET -Path "/tickets/schedules/$ScheduleId"
    $item = $detail.Body.data.inventories | Where-Object { [long]$_.id -eq $InventoryId } | Select-Object -First 1
    return [int]$item.availableStock
}

Write-Host "=== Train Ticket System API Smoke Test ==="
Write-Host "Base URL: $BaseUrl"

# 1. Health and public query
$health = Invoke-Api -Method GET -Path "/health"
Check ($health.Status -eq 200 -and $health.Body.data.status -eq "UP") "Health endpoint returns UP"

$stations = Invoke-Api -Method GET -Path "/stations"
Check ($stations.Status -eq 200 -and $stations.Body.data.Count -ge 15) "Public station list returns enabled stations"

$date = (Get-Date).AddDays(2).ToString("yyyy-MM-dd")
$search = Invoke-Api -Method GET -Path "/tickets/search?fromStationId=1&toStationId=2&date=$date"
$g101 = $search.Body.data.records | Where-Object { $_.trainNo -eq "G101" } | Select-Object -First 1
Check ($search.Status -eq 200 -and $null -ne $g101) "Search Beijing South -> Shanghai Hongqiao (+2 days) finds G101"

$seat = $g101.inventories | Where-Object { $_.seatType -eq "SECOND_CLASS" } | Select-Object -First 1
Check ($null -ne $seat -and [int]$seat.availableStock -gt 2) "G101 second-class seat is available for booking"
$scheduleId = [long]$g101.id
$inventoryId = [long]$seat.id
$initialStock = [int]$seat.availableStock

$sorted = Invoke-Api -Method GET -Path "/tickets/search?fromStationId=1&toStationId=2&date=$date&trainType=HIGH_SPEED&minPrice=500&maxPrice=600&sort=price"
Check ($sorted.Status -eq 200 -and $sorted.Body.data.total -ge 2) "Search filters (train type + price range + sort) work"

# 2. Authentication and authorization
$noToken = Invoke-Api -Method GET -Path "/admin/dashboard"
Check ($noToken.Status -eq 401) "Admin endpoint without token returns 401"

$adminLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "admin"; password = "Admin@123" }
Check ($adminLogin.Status -eq 200 -and $adminLogin.Body.data.user.role -eq "ADMIN") "Admin login succeeds"
$adminToken = $adminLogin.Body.data.token

$demoLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "demo"; password = "User@123" }
Check ($demoLogin.Status -eq 200 -and $demoLogin.Body.data.user.role -eq "USER") "Demo user login succeeds"
$demoToken = $demoLogin.Body.data.token

$forbidden = Invoke-Api -Method GET -Path "/admin/dashboard" -Token $demoToken
Check ($forbidden.Status -eq 403) "Normal user accessing admin endpoint returns 403"

$badLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "demo"; password = "WrongPass1" }
Check ($badLogin.Status -eq 401) "Wrong password returns 401"

# 3. Register, profile, change password
$suffix = Get-Random -Minimum 10000 -Maximum 99999
$username = "smoke$suffix"
$register = Invoke-Api -Method POST -Path "/auth/register" -Body @{
    username = $username
    password = "Smoke@1234"
    realName  = "Smoke Tester"
    phone     = "13912345678"
    email     = "smoke@example.com"
}
Check ($register.Status -eq 200 -and $register.Body.data.token.Length -gt 20) "Register returns JWT and user profile"
$newUserId = [long]$register.Body.data.user.id
$userToken = $register.Body.data.token

$profileUpdate = Invoke-Api -Method PUT -Path "/users/me" -Token $userToken -Body @{
    realName = "Smoke Tester Updated"
    phone    = "13912345679"
    email    = "smoke.updated@example.com"
}
Check ($profileUpdate.Status -eq 200 -and $profileUpdate.Body.data.realName -eq "Smoke Tester Updated") "Update personal profile succeeds"

$wrongOldPassword = Invoke-Api -Method PUT -Path "/users/me/password" -Token $userToken -Body @{
    oldPassword = "Wrong@9999"
    newPassword = "Smoke@5678"
}
Check ($wrongOldPassword.Status -eq 400) "Change password rejects wrong old password"

$changePassword = Invoke-Api -Method PUT -Path "/users/me/password" -Token $userToken -Body @{
    oldPassword = "Smoke@1234"
    newPassword = "Smoke@5678"
}
Check ($changePassword.Status -eq 200) "Change password succeeds with correct old password"

$relogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = $username; password = "Smoke@5678" }
Check ($relogin.Status -eq 200) "Login with new password succeeds"
$userToken = $relogin.Body.data.token

# 4. Order lifecycle: create -> pay -> preview refund -> refund -> duplicate refund rejected
$orderBody = @{
    scheduleId  = $scheduleId
    inventoryId = $inventoryId
    contactPhone = "13912345679"
    passengers  = @(@{ passengerName = "Smoke Passenger"; idCard = "330102199005061234" })
}
$createOrder = Invoke-Api -Method POST -Path "/orders" -Token $userToken -Body $orderBody
Check ($createOrder.Status -eq 200 -and $createOrder.Body.data.status -eq "PENDING_PAYMENT") "Create order returns PENDING_PAYMENT"
$orderId = [long]$createOrder.Body.data.id
$totalAmount = [decimal]$createOrder.Body.data.totalAmount
$stockAfterCreate = Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId
Check ($stockAfterCreate -eq ($initialStock - 1)) "Stock is deducted by 1 after order creation"

$pay = Invoke-Api -Method POST -Path "/orders/$orderId/pay" -Token $userToken -Body @{ paymentMethod = "ALIPAY" }
Check ($pay.Status -eq 200 -and $pay.Body.data.status -eq "PAID" -and $pay.Body.data.paymentMethod -eq "ALIPAY") "Simulated payment succeeds and order becomes PAID"
$stockAfterPay = Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId
Check ($stockAfterPay -eq ($initialStock - 1)) "Payment does not change the already-deducted stock"

$payAgain = Invoke-Api -Method POST -Path "/orders/$orderId/pay" -Token $userToken -Body @{ paymentMethod = "ALIPAY" }
Check ($payAgain.Status -eq 409) "Paying an already paid order returns 409"

$preview = Invoke-Api -Method GET -Path "/orders/$orderId/refund-preview" -Token $userToken
$rate = [decimal]$preview.Body.data.feeRate
$expectedFee = [decimal][math]::Round($totalAmount * $rate, 2, [System.MidpointRounding]::AwayFromZero)
$expectedRefund = $totalAmount - $expectedFee
Check ($preview.Status -eq 200 -and $preview.Body.data.refundable -eq $true) "Refund preview reports order as refundable"
Check ([decimal]$preview.Body.data.feeAmount -eq $expectedFee -and [decimal]$preview.Body.data.refundAmount -eq $expectedRefund) "Refund preview fee and amount match policy"

$refund = Invoke-Api -Method POST -Path "/orders/$orderId/refund" -Token $userToken -Body @{ reason = "Smoke test refund" }
Check ($refund.Status -eq 200 -and $refund.Body.data.status -eq "REFUNDED") "Refund succeeds and order becomes REFUNDED"
Check ([decimal]$refund.Body.data.refundAmount -eq $expectedRefund -and $refund.Body.data.refundNo.Length -gt 5) "Refund amount and refund number are recorded"
$stockAfterRefund = Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId
Check ($stockAfterRefund -eq $initialStock) "Stock is restored after refund"

$refundAgain = Invoke-Api -Method POST -Path "/orders/$orderId/refund" -Token $userToken -Body @{ reason = "Duplicate refund" }
Check ($refundAgain.Status -eq 409) "Duplicate refund returns 409"
$stockAfterDuplicate = Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId
Check ($stockAfterDuplicate -eq $initialStock) "Duplicate refund does not restore stock twice"

$previewAfterRefund = Invoke-Api -Method GET -Path "/orders/$orderId/refund-preview" -Token $userToken
Check ($previewAfterRefund.Status -eq 200 -and $previewAfterRefund.Body.data.refundable -eq $false) "Refund preview after refund is not refundable"

# 5. Cancel pending order and admin cancel pending order
$order2 = Invoke-Api -Method POST -Path "/orders" -Token $userToken -Body $orderBody
$order2Id = [long]$order2.Body.data.id
Check ((Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId) -eq ($initialStock - 1)) "Second order deducts stock"
$cancel = Invoke-Api -Method POST -Path "/orders/$order2Id/cancel" -Token $userToken
Check ($cancel.Status -eq 200 -and $cancel.Body.data.status -eq "CANCELLED") "User cancels pending order"
Check ((Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId) -eq $initialStock) "Stock is restored after user cancellation"
$payCancelled = Invoke-Api -Method POST -Path "/orders/$order2Id/pay" -Token $userToken -Body @{ paymentMethod = "WECHAT" }
Check ($payCancelled.Status -eq 409) "Paying a cancelled order returns 409"

$order3 = Invoke-Api -Method POST -Path "/orders" -Token $userToken -Body $orderBody
$order3Id = [long]$order3.Body.data.id
$adminCancel = Invoke-Api -Method POST -Path "/admin/orders/$order3Id/cancel" -Token $adminToken
Check ($adminCancel.Status -eq 200 -and $adminCancel.Body.data.status -eq "CANCELLED") "Admin cancels pending order"
Check ((Get-InventoryStock -ScheduleId $scheduleId -InventoryId $inventoryId) -eq $initialStock) "Stock is restored after admin cancellation"

$adminOrder = Invoke-Api -Method GET -Path "/admin/orders/$order3Id" -Token $adminToken
Check ($adminOrder.Status -eq 200 -and $adminOrder.Body.data.passengers.Count -eq 1) "Admin order detail includes passengers"

# 6. Admin station CRUD
$letters = -join (65..90 | Get-Random -Count 3 | ForEach-Object { [char]$_ })
$stationName = "Smoke Station $suffix"
$stationBody = @{ code = $letters; name = $stationName; city = "Smoke City"; province = "Smoke Province"; status = 1 }
$createdStation = Invoke-Api -Method POST -Path "/admin/stations" -Token $adminToken -Body $stationBody
Check ($createdStation.Status -eq 200 -and $createdStation.Body.data.code -eq $letters) "Admin creates station"
$stationId = [long]$createdStation.Body.data.id
$dupStation = Invoke-Api -Method POST -Path "/admin/stations" -Token $adminToken -Body $stationBody
Check ($dupStation.Status -eq 409) "Duplicate station code returns 409"
$updatedStation = Invoke-Api -Method PUT -Path "/admin/stations/$stationId" -Token $adminToken -Body @{
    code = $letters; name = $stationName; city = "Updated City"; province = "Smoke Province"; status = 0
}
Check ($updatedStation.Status -eq 200 -and $updatedStation.Body.data.status -eq 0) "Admin updates station"
$deletedStation = Invoke-Api -Method DELETE -Path "/admin/stations/$stationId" -Token $adminToken
Check ($deletedStation.Status -eq 200) "Admin deletes unreferenced station"
$referencedStation = Invoke-Api -Method DELETE -Path "/admin/stations/1" -Token $adminToken
Check ($referencedStation.Status -eq 409) "Referenced station cannot be deleted"

# 7. Admin user status management and dashboard
$disableUser = Invoke-Api -Method PATCH -Path "/admin/users/$newUserId/status" -Token $adminToken -Body @{ status = 0 }
Check ($disableUser.Status -eq 200 -and $disableUser.Body.data.status -eq 0) "Admin disables user"
$disabledLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = $username; password = "Smoke@5678" }
Check ($disabledLogin.Status -eq 403) "Disabled user cannot login"
$oldToken = Invoke-Api -Method GET -Path "/users/me" -Token $userToken
Check ($oldToken.Status -eq 401) "Disabled user's existing token is rejected"

$dashboard = Invoke-Api -Method GET -Path "/admin/dashboard" -Token $adminToken
Check ($dashboard.Status -eq 200 -and $dashboard.Body.data.orderTrend.Count -eq 7) "Admin dashboard returns 7-day trend"
Check ($dashboard.Body.data.userCount -ge 5 -and $dashboard.Body.data.stationCount -ge 15 -and $dashboard.Body.data.trainCount -ge 16) "Dashboard contains core business metrics"

Write-Host ""
Write-Host "Smoke test summary: $($script:passed) passed, $($script:failed) failed"
if ($script:failed -gt 0) {
    exit 1
}
exit 0
