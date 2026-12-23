param(
    [string]$BaseUrl = "http://localhost:8080/api"
)

# End-to-end API smoke test (system test) for Campus Lost & Found against a running backend.
# Seed accounts: admin / Admin@123, demo user 1145141919810 / 123456.
# Temporary users are registered/created by the test itself.
# NOTE: keep this file ASCII-only so Windows PowerShell 5.1 parses it without a BOM.
# It creates temporary users/posts/claims/categories/locations; reset the business DB after running if needed.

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

function Invoke-Upload {
    param(
        [string]$Path,
        [string]$Token,
        [byte[]]$Bytes,
        [string]$FileName = "smoke.png",
        [string]$ContentType = "image/png"
    )
    Add-Type -AssemblyName System.Net.Http
    $client = New-Object System.Net.Http.HttpClient
    try {
        $client.DefaultRequestHeaders.Authorization =
            New-Object System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", $Token)
        $content = New-Object System.Net.Http.MultipartFormDataContent
        $fileContent = New-Object System.Net.Http.ByteArrayContent(,$Bytes)
        $fileContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse($ContentType)
        $content.Add($fileContent, "file", $FileName)
        $response = $client.PostAsync($BaseUrl + $Path, $content).Result
        $text = $response.Content.ReadAsStringAsync().Result
        $parsed = $null
        try { $parsed = $text | ConvertFrom-Json } catch { $parsed = $null }
        return [pscustomobject]@{ Status = [int]$response.StatusCode; Body = $parsed }
    } finally {
        $client.Dispose()
    }
}

# Unicode helpers keep this script ASCII-only.
$TXT_MALE = [string][char]0x7537
$TXT_JUNIOR = [string]([char]0x5927) + [string]([char]0x4E09)
$TXT_CS = [string]([char]0x8BA1) + [string]([char]0x7B97) + [string]([char]0x673A) + [string]([char]0x79D1) + [string]([char]0x5B66) + [string]([char]0x4E0E) + [string]([char]0x6280) + [string]([char]0x672F)
$TXT_CLASS4 = "4" + [string][char]0x73ED
$TXT_MENG = [string]::Concat([char]0x5B5F, [char]0x946B, [char]0x6770)

$eventTime = (Get-Date).AddHours(-1).ToString("yyyy-MM-ddTHH:mm:ss")
$suffix = Get-Random -Minimum 100000 -Maximum 999999
$smokeTitle = "smoke-post-$suffix"

Write-Host "=== Campus Lost & Found API Smoke Test ==="
Write-Host "Base URL: $BaseUrl"

# ------------------------------------------------------------
# 1. Health and public queries
# ------------------------------------------------------------
$health = Invoke-Api -Method GET -Path "/health"
Check ($health.Status -eq 200 -and $health.Body.data.status -eq "UP") "Health endpoint returns UP"

$categories = Invoke-Api -Method GET -Path "/categories"
Check ($categories.Status -eq 200 -and $categories.Body.data.Count -ge 7) "Public category list returns enabled categories"

$locations = Invoke-Api -Method GET -Path "/locations"
Check ($locations.Status -eq 200 -and $locations.Body.data.Count -ge 10) "Public location list returns enabled locations"

$hot = Invoke-Api -Method GET -Path "/locations/hot"
Check ($hot.Status -eq 200 -and $hot.Body.data.Count -ge 1 -and $hot.Body.data.Count -le 6) "Hot locations endpoint returns Top list"

$publicPosts = Invoke-Api -Method GET -Path "/posts?page=1&size=50"
$allPublished = $true
$photoSeeds = 0
foreach ($p in $publicPosts.Body.data.records) {
    if ($p.status -ne "PUBLISHED") { $allPublished = $false }
    if ($null -ne $p.coverImage -and $p.coverImage -ne "") { $photoSeeds++ }
}
Check ($publicPosts.Status -eq 200 -and $publicPosts.Body.data.total -ge 2) "Public post list returns seeded published posts"
Check ($allPublished) "Public post list only contains PUBLISHED records"
Check ($photoSeeds -eq 2) "Only the two provided real-photo seed posts have cover images"

$powerbankPost = $publicPosts.Body.data.records | Where-Object { $_.coverImage -eq "/uploads/images/seed-xiaomi-powerbank-619.jpg" } | Select-Object -First 1
Check ($null -ne $powerbankPost -and $powerbankPost.locationName -ne "") "Seed powerbank post with real photo is listed"
$earbudsPost = $publicPosts.Body.data.records | Where-Object { $_.coverImage -eq "/uploads/images/seed-oppo-earbuds-621.jpg" } | Select-Object -First 1
Check ($null -ne $earbudsPost) "Seed OPPO earbuds post with real photo is listed"
if ($null -ne $powerbankPost) {
    $photoDetail = Invoke-Api -Method GET -Path ("/posts/" + $powerbankPost.id)
    Check ($photoDetail.Status -eq 200 -and $photoDetail.Body.data.images.Count -eq 1) "Seed powerbank detail returns its real image"
}
if ($null -ne $earbudsPost) {
    $photoDetail2 = Invoke-Api -Method GET -Path ("/posts/" + $earbudsPost.id)
    Check ($photoDetail2.Status -eq 200 -and $photoDetail2.Body.data.images.Count -eq 1) "Seed earbuds detail returns its real image"
}
$origin = $BaseUrl -replace "/api$", ""
try {
    $imgResp = Invoke-WebRequest -Uri ($origin + "/uploads/images/seed-xiaomi-powerbank-619.jpg") -UseBasicParsing -TimeoutSec 20
    $ct = [string]$imgResp.Headers["Content-Type"]
    Check ($imgResp.StatusCode -eq 200 -and $ct -like "image/jpeg*") "Seed powerbank photo is publicly accessible as image/jpeg"
} catch { Check ($false) "Seed powerbank photo is publicly accessible as image/jpeg" }
try {
    $imgResp2 = Invoke-WebRequest -Uri ($origin + "/uploads/images/seed-oppo-earbuds-621.jpg") -UseBasicParsing -TimeoutSec 20
    $ct2 = [string]$imgResp2.Headers["Content-Type"]
    Check ($imgResp2.StatusCode -eq 200 -and $ct2 -like "image/jpeg*") "Seed earbuds photo is publicly accessible as image/jpeg"
} catch { Check ($false) "Seed earbuds photo is publicly accessible as image/jpeg" }

$detailBefore = Invoke-Api -Method GET -Path "/posts/1"
$viewsBefore = [int]$detailBefore.Body.data.viewCount
$detailAfter = Invoke-Api -Method GET -Path "/posts/1"
Check ($detailAfter.Status -eq 200 -and [int]$detailAfter.Body.data.viewCount -eq ($viewsBefore + 1)) "Public detail increments view count"
Check ($detailAfter.Body.data.images.Count -eq 1) "Seed post detail returns its real image"

$byType = Invoke-Api -Method GET -Path "/posts?postType=FOUND&size=50"
$typeOk = $true
foreach ($p in $byType.Body.data.records) { if ($p.postType -ne "FOUND") { $typeOk = $false } }
Check ($byType.Status -eq 200 -and $byType.Body.data.total -ge 2 -and $typeOk) "Filter by postType=FOUND works"

$byCategory = Invoke-Api -Method GET -Path "/posts?categoryId=2&size=50"
$catOk = $true
foreach ($p in $byCategory.Body.data.records) { if ([int]$p.categoryId -ne 2) { $catOk = $false } }
Check ($byCategory.Status -eq 200 -and $byCategory.Body.data.total -ge 2 -and $catOk) "Filter by categoryId works"

$byLocation = Invoke-Api -Method GET -Path "/posts?locationId=11&size=50"
$locOk = $true
foreach ($p in $byLocation.Body.data.records) { if ([int]$p.locationId -ne 11) { $locOk = $false } }
Check ($byLocation.Status -eq 200 -and $byLocation.Body.data.total -ge 1 -and $locOk) "Filter by locationId works"

$from = (Get-Date).AddDays(-2).ToString("yyyy-MM-dd")
$to = (Get-Date).ToString("yyyy-MM-dd")
$byDate = Invoke-Api -Method GET -Path "/posts?dateFrom=$from&dateTo=$to&size=50"
Check ($byDate.Status -eq 200 -and $byDate.Body.data.total -ge 1) "Filter by dateFrom/dateTo works"

$sorted = Invoke-Api -Method GET -Path "/posts?sort=eventTime&size=20"
$sortOk = $true
$prev = $null
foreach ($p in $sorted.Body.data.records) {
    if ($null -ne $prev -and [string]$prev -lt [string]$p.eventTime) { $sortOk = $false }
    $prev = $p.eventTime
}
Check ($sorted.Status -eq 200 -and $sortOk) "Sort by eventTime descending works"

$badRange = Invoke-Api -Method GET -Path "/posts?dateFrom=$to&dateTo=$from"
Check ($badRange.Status -eq 400) "Invalid date range returns 400"
$badSort = Invoke-Api -Method GET -Path "/posts?sort=hot"
Check ($badSort.Status -eq 400) "Unknown sort returns 400"
$badPage = Invoke-Api -Method GET -Path "/posts?page=0"
Check ($badPage.Status -eq 400) "Invalid page returns 400"
$badSize = Invoke-Api -Method GET -Path "/posts?size=100"
Check ($badSize.Status -eq 400) "Size over limit returns 400"

$pendingDetail = Invoke-Api -Method GET -Path "/posts/13"
Check ($pendingDetail.Status -eq 404) "Pending review post detail returns 404"
$rejectedDetail = Invoke-Api -Method GET -Path "/posts/14"
Check ($rejectedDetail.Status -eq 404) "Rejected post detail returns 404"
$offShelfDetail = Invoke-Api -Method GET -Path "/posts/15"
Check ($offShelfDetail.Status -eq 404) "Off-shelf post detail returns 404"

# ------------------------------------------------------------
# 2. Authentication, authorization and profile
# ------------------------------------------------------------
$noToken = Invoke-Api -Method GET -Path "/admin/dashboard"
Check ($noToken.Status -eq 401) "Admin endpoint without token returns 401"
$badToken = Invoke-Api -Method GET -Path "/users/me" -Token "invalid.token.value"
Check ($badToken.Status -eq 401) "Invalid JWT returns 401"

$adminLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "admin"; password = "Admin@123" }
Check ($adminLogin.Status -eq 200 -and $adminLogin.Body.data.user.role -eq "ADMIN") "Admin login succeeds"
$adminToken = $adminLogin.Body.data.token

$demoLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "1145141919810"; password = "123456" }
$demoUser = $demoLogin.Body.data.user
Check ($demoLogin.Status -eq 200 -and $demoUser.role -eq "USER") "Demo account 1145141919810 / 123456 login succeeds"
Check ($demoUser.realName -eq $TXT_MENG -and $demoUser.gender -eq $TXT_MALE -and $demoUser.grade -eq $TXT_JUNIOR) "Demo profile shows name/gender/grade"
Check ($demoUser.major -eq $TXT_CS -and $demoUser.className -eq $TXT_CLASS4 -and $demoUser.studentNo -eq "2400303409") "Demo profile shows major/class/studentNo"
Check ($null -eq $demoUser.PSObject.Properties["email"]) "User profile has no email field"
$demoToken = $demoLogin.Body.data.token

$forbidden = Invoke-Api -Method GET -Path "/admin/dashboard" -Token $demoToken
Check ($forbidden.Status -eq 403) "Normal user accessing admin endpoint returns 403"

$badLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "1145141919810"; password = "WrongPass1" }
Check ($badLogin.Status -eq 401) "Wrong password returns 401"

$username = "smoke$suffix"
$register = Invoke-Api -Method POST -Path "/auth/register" -Body @{
    username = $username; password = "Smoke@1234"; realName = "Smoke User"; phone = "13912340000"
    gender = $TXT_MALE; grade = $TXT_JUNIOR; major = $TXT_CS; className = $TXT_CLASS4; studentNo = "2400$suffix"
}
Check ($register.Status -eq 200 -and $register.Body.data.user.username -eq $username) "Register returns token and user"
$smokeToken = $register.Body.data.token
$smokeId = [long]$register.Body.data.user.id

$dupRegister = Invoke-Api -Method POST -Path "/auth/register" -Body @{ username = $username; password = "Smoke@1234"; realName = "Dup" }
Check ($dupRegister.Status -eq 409) "Duplicate username register returns 409"

$weakRegister = Invoke-Api -Method POST -Path "/auth/register" -Body @{ username = "weak$suffix"; password = "123456"; realName = "Weak" }
Check ($weakRegister.Status -eq 400) "Weak password register returns 400"

$profile = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = $username; password = "Smoke@1234" }
$smokeLoginToken = $profile.Body.data.token
$me = Invoke-Api -Method GET -Path "/users/me" -Token $smokeLoginToken
Check ($me.Status -eq 200 -and $me.Body.data.studentNo -eq "2400$suffix" -and $me.Body.data.major -eq $TXT_CS) "GET /users/me returns extended profile"

$updateProfile = Invoke-Api -Method PUT -Path "/users/me" -Token $smokeLoginToken -Body @{
    realName = "Smoke Updated"; phone = "13912340001"; gender = $TXT_MALE; grade = $TXT_JUNIOR
    major = $TXT_CS; className = $TXT_CLASS4; studentNo = "2400$suffix"
}
Check ($updateProfile.Status -eq 200 -and $updateProfile.Body.data.realName -eq "Smoke Updated") "PUT /users/me updates profile"

$wrongOld = Invoke-Api -Method PUT -Path "/users/me/password" -Token $smokeLoginToken -Body @{ oldPassword = "Wrong@123"; newPassword = "Smoke@5678" }
Check ($wrongOld.Status -eq 400) "Change password with wrong old password returns 400"
$changePwd = Invoke-Api -Method PUT -Path "/users/me/password" -Token $smokeLoginToken -Body @{ oldPassword = "Smoke@1234"; newPassword = "Smoke@5678" }
Check ($changePwd.Status -eq 200) "Change password succeeds"
$oldPwdLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = $username; password = "Smoke@1234" }
Check ($oldPwdLogin.Status -eq 401) "Old password no longer works"
$newPwdLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = $username; password = "Smoke@5678" }
Check ($newPwdLogin.Status -eq 200) "New password login succeeds"
$smokeToken = $newPwdLogin.Body.data.token

# ------------------------------------------------------------
# 3. Publish -> review -> reject -> edit -> approve -> edit in public -> upload image
# ------------------------------------------------------------
$newPostBody = @{
    postType = "FOUND"; title = $smokeTitle; categoryId = 2; locationId = 1
    placeDetail = "Library 1F hall"; eventTime = $eventTime
    description = "Smoke test found item description with enough detail for review and claim matching."
    imageUrls = @()
}
$createdPost = Invoke-Api -Method POST -Path "/posts" -Token $smokeToken -Body $newPostBody
Check ($createdPost.Status -eq 200 -and $createdPost.Body.data.status -eq "PENDING_REVIEW") "Create post enters PENDING_REVIEW"
Check ($null -eq $createdPost.Body.data.coverImage -and $createdPost.Body.data.images.Count -eq 0) "New post without images has empty cover and images"
$postId = [long]$createdPost.Body.data.id

$hiddenDetail = Invoke-Api -Method GET -Path "/posts/$postId"
Check ($hiddenDetail.Status -eq 404) "Pending post is not publicly visible"
$hiddenSearch = Invoke-Api -Method GET -Path "/posts?keyword=$smokeTitle"
Check ($hiddenSearch.Status -eq 200 -and $hiddenSearch.Body.data.total -eq 0) "Pending post is not publicly searchable"

$adminPending = Invoke-Api -Method GET -Path "/admin/posts?keyword=$smokeTitle" -Token $adminToken
Check ($adminPending.Status -eq 200 -and $adminPending.Body.data.total -eq 1) "Admin can search pending post"

$rejectNoRemark = Invoke-Api -Method POST -Path "/admin/posts/$postId/review" -Token $adminToken -Body @{ approved = $false }
Check ($rejectNoRemark.Status -eq 400) "Reject post without auditRemark returns 400"
$rejected = Invoke-Api -Method POST -Path "/admin/posts/$postId/review" -Token $adminToken -Body @{ approved = $false; auditRemark = "Please add more details" }
Check ($rejected.Status -eq 200 -and $rejected.Body.data.status -eq "REJECTED") "Admin reject sets REJECTED"
$dupReview = Invoke-Api -Method POST -Path "/admin/posts/$postId/review" -Token $adminToken -Body @{ approved = $true }
Check ($dupReview.Status -eq 409) "Reviewing a terminal post returns 409"

$editRejected = Invoke-Api -Method PUT -Path "/my/posts/$postId" -Token $smokeToken -Body $newPostBody
Check ($editRejected.Status -eq 200 -and $editRejected.Body.data.status -eq "PENDING_REVIEW") "Editing rejected post resubmits for review"

$unreadBeforeApprove = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $smokeToken).Body.data.unreadCount
$approved = Invoke-Api -Method POST -Path "/admin/posts/$postId/review" -Token $adminToken -Body @{ approved = $true }
Check ($approved.Status -eq 200 -and $approved.Body.data.status -eq "PUBLISHED") "Admin approve sets PUBLISHED"
$unreadAfterApprove = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $smokeToken).Body.data.unreadCount
Check ($unreadAfterApprove -eq ($unreadBeforeApprove + 1)) "Approval creates unread notification"
$latestNotice = (Invoke-Api -Method GET -Path "/notifications?page=1&size=1" -Token $smokeToken).Body.data.records[0]
Check ($latestNotice.type -eq "POST_APPROVED") "Latest notification type is POST_APPROVED"

$publicNow = Invoke-Api -Method GET -Path "/posts/$postId"
Check ($publicNow.Status -eq 200 -and $publicNow.Body.data.status -eq "PUBLISHED") "Approved post is publicly visible"

# Publisher edits a PUBLISHED post directly (status stays PUBLISHED)
$editPublished = @{
    postType = "FOUND"; title = "$smokeTitle-edited"; categoryId = 2; locationId = 1
    placeDetail = "Library 1F service desk"; eventTime = $eventTime
    description = "Updated smoke test found item description with even more details and image replacement."
    imageUrls = @()
}
$res = Invoke-Api -Method PUT -Path "/my/posts/$postId" -Token $smokeToken -Body $editPublished
Check ($res.Status -eq 200 -and $res.Body.data.status -eq "PUBLISHED" -and $res.Body.data.title -eq "$smokeTitle-edited") "Editing PUBLISHED post takes effect immediately without re-review"

# Upload image (valid PNG magic bytes) and attach it to the PUBLISHED post
$png = [byte[]](0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D)
$upload = Invoke-Upload -Path "/files/images" -Token $smokeToken -Bytes $png -FileName "smoke.png" -ContentType "image/png"
Check ($upload.Status -eq 200 -and $upload.Body.data.url -like "/uploads/images/*.png") "Valid PNG upload returns /uploads/images URL"
$uploadUrl = $upload.Body.data.url
$badUpload = Invoke-Upload -Path "/files/images" -Token $smokeToken -Bytes ([System.Text.Encoding]::UTF8.GetBytes("not an image")) -FileName "fake.png" -ContentType "image/png"
Check ($badUpload.Status -eq 400) "Fake image content is rejected by magic-byte validation"
$anonUpload = Invoke-Upload -Path "/files/images" -Token "" -Bytes $png -FileName "anon.png" -ContentType "image/png"
Check ($anonUpload.Status -eq 401) "Anonymous upload returns 401"

$withImage = @{
    postType = "FOUND"; title = "$smokeTitle-edited"; categoryId = 2; locationId = 1
    placeDetail = "Library 1F service desk"; eventTime = $eventTime
    description = "Updated smoke test found item description with even more details and image replacement."
    imageUrls = @($uploadUrl)
}
$res = Invoke-Api -Method PUT -Path "/my/posts/$postId" -Token $smokeToken -Body $withImage
Check ($res.Status -eq 200 -and $res.Body.data.status -eq "PUBLISHED" -and $res.Body.data.coverImage -eq $uploadUrl) "PUBLISHED post accepts real uploaded image"
$publicWithImage = Invoke-Api -Method GET -Path "/posts/$postId"
Check ($publicWithImage.Status -eq 200 -and $publicWithImage.Body.data.coverImage -eq $uploadUrl -and $publicWithImage.Body.data.images.Count -eq 1) "Public detail reflects updated image immediately"

$badImagePost = @{
    postType = "FOUND"; title = "smoke-bad-image-$suffix"; categoryId = 2; locationId = 1
    placeDetail = "Library"; eventTime = $eventTime
    description = "Smoke test with illegal image URL should fail validation on create."
    imageUrls = @("/seed/default.svg")
}
$badImgRes = Invoke-Api -Method POST -Path "/posts" -Token $smokeToken -Body $badImagePost
Check ($badImgRes.Status -eq 400) "Legacy /seed image URL is rejected"

# Publisher off-shelf and relist
$offShelf = Invoke-Api -Method PATCH -Path "/my/posts/$postId/off-shelf" -Token $smokeToken
Check ($offShelf.Status -eq 200 -and $offShelf.Body.data.status -eq "OFF_SHELF") "Publisher off-shelf sets OFF_SHELF"
$offDetail = Invoke-Api -Method GET -Path "/posts/$postId"
Check ($offDetail.Status -eq 404) "Off-shelf post is not publicly visible"
$relisted = Invoke-Api -Method PATCH -Path "/my/posts/$postId/relist" -Token $smokeToken
Check ($relisted.Status -eq 200 -and $relisted.Body.data.status -eq "PUBLISHED") "Publisher relist restores PUBLISHED"
$adminOffShelf = Invoke-Api -Method PATCH -Path "/admin/posts/$postId/off-shelf" -Token $adminToken -Body @{ auditRemark = "Smoke test violation" }
Check ($adminOffShelf.Status -eq 200 -and $adminOffShelf.Body.data.status -eq "OFF_SHELF") "Admin violation off-shelf sets OFF_SHELF with remark"
$relistBlocked = Invoke-Api -Method PATCH -Path "/my/posts/$postId/relist" -Token $smokeToken
Check ($relistBlocked.Status -eq 409) "Post off-shelved by admin cannot be relisted directly"

# ------------------------------------------------------------
# 4. Claim lifecycle
# ------------------------------------------------------------
$aliceUsername = "smokealice$suffix"
$aliceRegister = Invoke-Api -Method POST -Path "/auth/register" -Body @{
    username = $aliceUsername; password = "User@123"; realName = "Smoke Publisher"
}
Check ($aliceRegister.Status -eq 200) "Second smoke publisher register succeeds"
$aliceToken = $aliceRegister.Body.data.token

$alicePostBody = @{
    postType = "FOUND"; title = "smoke-claim-$suffix"; categoryId = 1; locationId = 2
    placeDetail = "Teaching Building 1 lobby"; eventTime = $eventTime
    description = "Found a campus card for smoke claim lifecycle test, please describe details to claim."
    imageUrls = @()
}
$alicePost = Invoke-Api -Method POST -Path "/posts" -Token $aliceToken -Body $alicePostBody
$claimPostId = [long]$alicePost.Body.data.id
$approveAlicePost = Invoke-Api -Method POST -Path "/admin/posts/$claimPostId/review" -Token $adminToken -Body @{ approved = $true }
Check ($approveAlicePost.Status -eq 200 -and $approveAlicePost.Body.data.status -eq "PUBLISHED") "Alice post approved for claim flow"

$ownClaim = Invoke-Api -Method POST -Path "/claims" -Token $aliceToken -Body @{
    postId = $claimPostId; proofDescription = "Claiming my own post should be rejected by service."; contactPhone = "13923456789"
}
Check ($ownClaim.Status -eq 400) "Cannot claim own post"

$shortProof = Invoke-Api -Method POST -Path "/claims" -Token $smokeToken -Body @{
    postId = $claimPostId; proofDescription = "short"; contactPhone = "13912340001"
}
Check ($shortProof.Status -eq 400) "Claim proof shorter than 10 chars returns 400"
$badPhone = Invoke-Api -Method POST -Path "/claims" -Token $smokeToken -Body @{
    postId = $claimPostId; proofDescription = "The card has a small sticker on the back and my name written on it."; contactPhone = "12345"
}
Check ($badPhone.Status -eq 400) "Invalid contact phone returns 400"

$unreadAliceBefore = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $aliceToken).Body.data.unreadCount
$claim = Invoke-Api -Method POST -Path "/claims" -Token $smokeToken -Body @{
    postId = $claimPostId; proofDescription = "The card has a small sticker on the back and my name written on it."; contactPhone = "13912340001"
}
Check ($claim.Status -eq 200 -and $claim.Body.data.status -eq "PENDING") "Submit claim returns PENDING"
$claimId = [long]$claim.Body.data.id
$unreadAliceAfter = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $aliceToken).Body.data.unreadCount
Check ($unreadAliceAfter -eq ($unreadAliceBefore + 1)) "Publisher receives CLAIM_SUBMITTED notification"

$dupClaim = Invoke-Api -Method POST -Path "/claims" -Token $smokeToken -Body @{
    postId = $claimPostId; proofDescription = "The card has a small sticker on the back and my name written on it."; contactPhone = "13912340001"
}
Check ($dupClaim.Status -eq 409) "Duplicate active claim returns 409"

$claimDetail = Invoke-Api -Method GET -Path "/claims/$claimId" -Token $smokeToken
Check ($claimDetail.Status -eq 200 -and $claimDetail.Body.data.postTitle -eq "smoke-claim-$suffix") "Claimant can read claim detail with post info"
$otherClaimDetail = Invoke-Api -Method GET -Path "/claims/$claimId" -Token $demoToken
Check ($otherClaimDetail.Status -eq 404) "Unrelated user cannot read claim detail"

$claimList = Invoke-Api -Method GET -Path "/claims?partyRole=CLAIMANT&postId=$claimPostId" -Token $smokeToken
Check ($claimList.Status -eq 200 -and $claimList.Body.data.total -eq 1) "Claimant list filters by postId"
$publisherList = Invoke-Api -Method GET -Path "/claims?partyRole=PUBLISHER&postId=$claimPostId" -Token $aliceToken
Check ($publisherList.Status -eq 200 -and $publisherList.Body.data.total -eq 1) "Publisher list filters by postId"
$badRole = Invoke-Api -Method GET -Path "/claims?partyRole=OTHER" -Token $aliceToken
Check ($badRole.Status -eq 400) "Invalid partyRole returns 400"

$approveByClaimant = Invoke-Api -Method POST -Path "/claims/$claimId/approve" -Token $smokeToken -Body @{ approved = $true }
Check ($approveByClaimant.Status -eq 404) "Claimant cannot approve own claim"

$unreadSmokeBefore = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $smokeToken).Body.data.unreadCount
$approveClaim = Invoke-Api -Method POST -Path "/claims/$claimId/approve" -Token $aliceToken -Body @{ approved = $true; reviewRemark = "Details match, meet at the service desk." }
Check ($approveClaim.Status -eq 200 -and $approveClaim.Body.data.status -eq "APPROVED") "Publisher approves claim"
Check ((Invoke-Api -Method GET -Path "/posts/$claimPostId").Body.data.status -eq "RESERVED") "Post becomes RESERVED after approval"
$unreadSmokeAfter = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $smokeToken).Body.data.unreadCount
Check ($unreadSmokeAfter -eq ($unreadSmokeBefore + 1)) "Claimant receives CLAIM_APPROVED notification"
$claimAgain = Invoke-Api -Method POST -Path "/claims/$claimId/approve" -Token $aliceToken -Body @{ approved = $true }
Check ($claimAgain.Status -eq 409) "Re-approving processed claim returns 409"
$completeByClaimant = Invoke-Api -Method POST -Path "/claims/$claimId/complete" -Token $smokeToken -Body @{}
Check ($completeByClaimant.Status -eq 404) "Claimant cannot confirm handover"

$complete = Invoke-Api -Method POST -Path "/claims/$claimId/complete" -Token $aliceToken -Body @{ handoverRemark = "Handed over at the service desk." }
Check ($complete.Status -eq 200 -and $complete.Body.data.status -eq "COMPLETED") "Publisher confirms handover -> COMPLETED"
Check ((Invoke-Api -Method GET -Path "/posts/$claimPostId").Body.data.status -eq "COMPLETED") "Post becomes COMPLETED after handover"
$latestSmoke = (Invoke-Api -Method GET -Path "/notifications?page=1&size=1" -Token $smokeToken).Body.data.records[0]
Check ($latestSmoke.type -eq "HANDOVER_COMPLETED") "Claimant receives HANDOVER_COMPLETED notification"

# Reject / cancel flow on a fresh post
$alicePost2 = Invoke-Api -Method POST -Path "/posts" -Token $aliceToken -Body @{
    postType = "LOST"; title = "smoke-claim2-$suffix"; categoryId = 5; locationId = 3
    placeDetail = "Teaching Building 2"; eventTime = $eventTime
    description = "Lost a blue bottle for smoke reject and cancel flow test, please contact me if found."
    imageUrls = @()
}
$claimPostId2 = [long]$alicePost2.Body.data.id
$approve2 = Invoke-Api -Method POST -Path "/admin/posts/$claimPostId2/review" -Token $adminToken -Body @{ approved = $true }
$claim2 = Invoke-Api -Method POST -Path "/claims" -Token $smokeToken -Body @{
    postId = $claimPostId2; proofDescription = "The bottle has a small bear sticker and a white cap, lost in class."; contactPhone = "13912340001"
}
$claimId2 = [long]$claim2.Body.data.id
$rejectNoRemark = Invoke-Api -Method POST -Path "/claims/$claimId2/reject" -Token $aliceToken -Body @{ approved = $false }
Check ($rejectNoRemark.Status -eq 400) "Reject claim without remark returns 400"
$rejectClaim = Invoke-Api -Method POST -Path "/claims/$claimId2/reject" -Token $aliceToken -Body @{ approved = $false; reviewRemark = "Please add sticker pattern details." }
Check ($rejectClaim.Status -eq 200 -and $rejectClaim.Body.data.status -eq "REJECTED") "Publisher rejects claim with remark"
$claim3 = Invoke-Api -Method POST -Path "/claims" -Token $smokeToken -Body @{
    postId = $claimPostId2; proofDescription = "The bottle has a brown bear sticker on the body and a white cap."; contactPhone = "13912340001"
}
Check ($claim3.Status -eq 200) "Rejected claimant may submit a new claim"
$claimId3 = [long]$claim3.Body.data.id
$cancelClaim = Invoke-Api -Method POST -Path "/claims/$claimId3/cancel" -Token $smokeToken -Body @{ reason = "Found it offline" }
Check ($cancelClaim.Status -eq 200 -and $cancelClaim.Body.data.status -eq "CANCELLED") "Claimant cancels pending claim"
$cancelAgain = Invoke-Api -Method POST -Path "/claims/$claimId3/cancel" -Token $smokeToken -Body @{}
Check ($cancelAgain.Status -eq 409) "Cancelling cancelled claim returns 409"

# ------------------------------------------------------------
# 5. Notifications read/read-all
# ------------------------------------------------------------
$noticeList = Invoke-Api -Method GET -Path "/notifications?page=1&size=5&unreadOnly=true" -Token $smokeToken
Check ($noticeList.Status -eq 200 -and $noticeList.Body.data.records.Count -ge 1) "Unread-only notification list works"
$noticeId = [long]$noticeList.Body.data.records[0].id
$markRead = Invoke-Api -Method PATCH -Path "/notifications/$noticeId/read" -Token $smokeToken
Check ($markRead.Status -eq 200 -and $markRead.Body.data.isRead -eq 1) "Mark single notification read"
$readAll = Invoke-Api -Method POST -Path "/notifications/read-all" -Token $smokeToken
Check ($readAll.Status -eq 200) "Mark all notifications read"
$unreadFinal = [int](Invoke-Api -Method GET -Path "/notifications/unread-count" -Token $smokeToken).Body.data.unreadCount
Check ($unreadFinal -eq 0) "Unread count is zero after read-all"

# ------------------------------------------------------------
# 6. Admin: users, categories, locations, posts, claims, dashboard
# ------------------------------------------------------------
$dashboard = Invoke-Api -Method GET -Path "/admin/dashboard" -Token $adminToken
$dbData = $dashboard.Body.data
Check ($dashboard.Status -eq 200 -and $dbData.userCount -ge 1 -and $dbData.categoryCount -ge 7 -and $dbData.locationCount -ge 10) "Dashboard summary counts are returned"
Check ($dbData.postTrend.Count -eq 7) "Dashboard 7-day trend has 7 points"
Check ($dbData.categoryDistribution.Count -ge 1) "Dashboard category distribution is non-empty"
Check ($dbData.hotLocations.Count -ge 1 -and $dbData.hotLocations.Count -le 5) "Dashboard hot locations Top 5"
Check ([decimal]$dbData.successRate -ge 0 -and [decimal]$dbData.successRate -le 100) "Dashboard success rate is within 0-100"

$adminUsers = Invoke-Api -Method GET -Path "/admin/users?page=1&size=50" -Token $adminToken
Check ($adminUsers.Status -eq 200 -and $adminUsers.Body.data.total -ge 4) "Admin user list works"
$searchedUser = Invoke-Api -Method GET -Path "/admin/users?keyword=1145141919810" -Token $adminToken
Check ($searchedUser.Status -eq 200 -and $searchedUser.Body.data.total -eq 1) "Admin user search by username/studentNo works"

$adminCreateBody = @{
    username = "adminmade$suffix"; password = "Init@1234"; realName = "Admin Made"; phone = "13512340000"
    gender = $TXT_MALE; grade = $TXT_JUNIOR; major = $TXT_CS; className = $TXT_CLASS4; studentNo = "2400$suffix"
    role = "USER"; status = 1
}
$adminCreate = Invoke-Api -Method POST -Path "/admin/users" -Token $adminToken -Body $adminCreateBody
Check ($adminCreate.Status -eq 200 -and $adminCreate.Body.data.studentNo -eq "2400$suffix") "Admin creates user with extended fields"
$adminUserId = [long]$adminCreate.Body.data.id
$adminUpdateBody = @{
    realName = "Admin Made Updated"; phone = "13512340000"
    gender = $TXT_MALE; grade = $TXT_JUNIOR; major = $TXT_CS; className = $TXT_CLASS4; studentNo = "2400$suffix"
    role = "USER"; status = 1
}
$adminUpdate = Invoke-Api -Method PUT -Path "/admin/users/$adminUserId" -Token $adminToken -Body $adminUpdateBody
Check ($adminUpdate.Status -eq 200 -and $adminUpdate.Body.data.realName -eq "Admin Made Updated") "Admin updates user"
$resetPwd = Invoke-Api -Method POST -Path "/admin/users/$adminUserId/reset-password" -Token $adminToken -Body @{ newPassword = "Reset@1234" }
Check ($resetPwd.Status -eq 200) "Admin resets user password"
$resetLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "adminmade$suffix"; password = "Reset@1234" }
Check ($resetLogin.Status -eq 200) "User can login with reset password"
$disableUser = Invoke-Api -Method PATCH -Path "/admin/users/$adminUserId/status" -Token $adminToken -Body @{ status = 0 }
Check ($disableUser.Status -eq 200) "Admin disables user"
$disabledLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "adminmade$suffix"; password = "Reset@1234" }
Check ($disabledLogin.Status -eq 403) "Disabled user cannot login"
$selfDisable = Invoke-Api -Method PATCH -Path "/admin/users/1/status" -Token $adminToken -Body @{ status = 0 }
Check ($selfDisable.Status -eq 400) "Admin cannot disable own account"
$deleteCreated = Invoke-Api -Method DELETE -Path "/admin/users/$adminUserId" -Token $adminToken
Check ($deleteCreated.Status -eq 200) "Admin deletes user without business data"
$deletedLogin = Invoke-Api -Method POST -Path "/auth/login" -Body @{ username = "adminmade$suffix"; password = "Reset@1234" }
Check ($deletedLogin.Status -eq 401) "Deleted user cannot login"
$deleteSelf = Invoke-Api -Method DELETE -Path "/admin/users/1" -Token $adminToken
Check ($deleteSelf.Status -eq 400) "Admin cannot delete own account"

$catName = "smoke-cat-$suffix"
$catCreate = Invoke-Api -Method POST -Path "/admin/categories" -Token $adminToken -Body @{ name = $catName; sortOrder = 90; status = 1 }
Check ($catCreate.Status -eq 200 -and $catCreate.Body.data.name -eq $catName) "Admin creates category"
$catId = [long]$catCreate.Body.data.id
$catDup = Invoke-Api -Method POST -Path "/admin/categories" -Token $adminToken -Body @{ name = $catName; sortOrder = 91; status = 1 }
Check ($catDup.Status -eq 409) "Duplicate category name returns 409"
$catUpdate = Invoke-Api -Method PUT -Path "/admin/categories/$catId" -Token $adminToken -Body @{ name = "$catName-upd"; sortOrder = 89; status = 0 }
Check ($catUpdate.Status -eq 200 -and $catUpdate.Body.data.status -eq 0) "Admin updates/disables category"
$catEnabled = Invoke-Api -Method GET -Path "/categories"
$catFound = $false
foreach ($c in $catEnabled.Body.data) { if ([long]$c.id -eq $catId) { $catFound = $true } }
Check (-not $catFound) "Disabled category is hidden from public list"
$catDelete = Invoke-Api -Method DELETE -Path "/admin/categories/$catId" -Token $adminToken
Check ($catDelete.Status -eq 200) "Admin deletes empty category"
$catInUse = Invoke-Api -Method DELETE -Path "/admin/categories/2" -Token $adminToken
Check ($catInUse.Status -eq 409) "Category with posts cannot be deleted"

$locName = "smoke-loc-$suffix"
$locCreate = Invoke-Api -Method POST -Path "/admin/locations" -Token $adminToken -Body @{ name = $locName; area = "Test Area"; sortOrder = 90; status = 1 }
Check ($locCreate.Status -eq 200 -and $locCreate.Body.data.name -eq $locName) "Admin creates location"
$locId = [long]$locCreate.Body.data.id
$locDup = Invoke-Api -Method POST -Path "/admin/locations" -Token $adminToken -Body @{ name = $locName; area = "Test Area"; sortOrder = 91; status = 1 }
Check ($locDup.Status -eq 409) "Duplicate location name returns 409"
$locUpdate = Invoke-Api -Method PUT -Path "/admin/locations/$locId" -Token $adminToken -Body @{ name = "$locName-upd"; area = "Test Area 2"; sortOrder = 89; status = 1 }
Check ($locUpdate.Status -eq 200 -and $locUpdate.Body.data.area -eq "Test Area 2") "Admin updates location"
$locDelete = Invoke-Api -Method DELETE -Path "/admin/locations/$locId" -Token $adminToken
Check ($locDelete.Status -eq 200) "Admin deletes unused location"
$locInUse = Invoke-Api -Method DELETE -Path "/admin/locations/1" -Token $adminToken
Check ($locInUse.Status -eq 409) "Location with posts cannot be deleted"

$pendingForAdmin = Invoke-Api -Method POST -Path "/posts" -Token $demoToken -Body @{
    postType = "FOUND"; title = "smoke-pending-$suffix"; categoryId = 2; locationId = 1
    placeDetail = "Smoke test pending location"; eventTime = $eventTime
    description = "Smoke test pending post for admin review filter check, enough characters here."
    imageUrls = @()
}
$adminPosts = Invoke-Api -Method GET -Path "/admin/posts?status=PENDING_REVIEW&size=50" -Token $adminToken
Check ($adminPosts.Status -eq 200 -and $adminPosts.Body.data.total -ge 1) "Admin post list filters by PENDING_REVIEW"
$adminClaims = Invoke-Api -Method GET -Path "/admin/claims?status=COMPLETED&size=50" -Token $adminToken
Check ($adminClaims.Status -eq 200 -and $adminClaims.Body.data.total -ge 1) "Admin claim list filters by COMPLETED"
$adminClaimDetail = Invoke-Api -Method GET -Path "/admin/claims/$claimId" -Token $adminToken
Check ($adminClaimDetail.Status -eq 200 -and $adminClaimDetail.Body.data.status -eq "COMPLETED") "Admin claim detail works"

$forbiddenCreateCat = Invoke-Api -Method POST -Path "/admin/categories" -Token $demoToken -Body @{ name = "x"; sortOrder = 1; status = 1 }
Check ($forbiddenCreateCat.Status -eq 403) "Normal user cannot create category"

Write-Host ""
Write-Host "=== Smoke Test Summary ==="
Write-Host ("Passed: {0}" -f $script:passed)
Write-Host ("Failed: {0}" -f $script:failed)
if ($script:failed -gt 0) {
    exit 1
}
Write-Host "ALL SMOKE CHECKS PASSED"
