param(
    [string]$BaseUrl = 'http://localhost:8081/api',
    [string]$Database = $env:EDGE_TEST_DATABASE,
    [string]$AdminEmail = $env:EDGE_TEST_ADMIN_EMAIL,
    [string]$AdminPassword = $env:EDGE_TEST_ADMIN_PASSWORD,
    [string]$MySqlRootPassword = $env:EDGE_TEST_MYSQL_ROOT_PASSWORD
)

$ErrorActionPreference = 'Stop'
if ($Database -notmatch '^cinereserve_edge_[a-zA-Z0-9_]+$') { throw 'EDGE_TEST_DATABASE must name an isolated cinereserve_edge_* schema.' }
if ([string]::IsNullOrWhiteSpace($AdminEmail) -or [string]::IsNullOrWhiteSpace($AdminPassword)) { throw 'Set EDGE_TEST_ADMIN_EMAIL and EDGE_TEST_ADMIN_PASSWORD for the test admin.' }
if ([string]::IsNullOrWhiteSpace($MySqlRootPassword)) { throw 'Set EDGE_TEST_MYSQL_ROOT_PASSWORD to enable the controlled payment-failure injection.' }

$bin = Join-Path $env:LOCALAPPDATA 'Programs\DockerDesktop\resources\bin'
$env:PATH = "$bin;$env:PATH"
$script:docker = Join-Path $bin 'docker.exe'
$script:db = $Database
$script:base = $BaseUrl.TrimEnd('/')
$script:results = [System.Collections.Generic.List[object]]::new()
$script:counter = 0

function Call-Api {
    param([string]$Method, [string]$Path, [string]$Token, [object]$Body, [hashtable]$Headers)
    $requestHeaders = @{}
    if ($Token) { $requestHeaders.Authorization = "Bearer $Token" }
    if ($Headers) { foreach ($key in $Headers.Keys) { $requestHeaders[$key] = $Headers[$key] } }
    $params = @{ Uri = "$script:base$Path"; Method = $Method; Headers = $requestHeaders; TimeoutSec = 20; ErrorAction = 'Stop' }
    if ($null -ne $Body) { $params.ContentType = 'application/json'; $params.Body = ($Body | ConvertTo-Json -Depth 10 -Compress) }
    try { return [pscustomobject]@{ Status = 200; Data = (Invoke-RestMethod @params); Error = '' } }
    catch {
        $status = 0
        if ($_.Exception.Response) { try { $status = [int]$_.Exception.Response.StatusCode } catch {} }
        return [pscustomobject]@{ Status = $status; Data = $null; Error = $_.ErrorDetails.Message }
    }
}

function Record-Result([int]$Number, [string]$Name, [bool]$Passed, [string]$Evidence) {
    $script:results.Add([pscustomobject]@{ Case = $Number; Name = $Name; Result = $(if ($Passed) { 'PASS' } else { 'FAIL' }); Evidence = $Evidence })
}

function New-Customer {
    $script:counter++
    $email = "edge-$($script:counter)-$([guid]::NewGuid().ToString('N').Substring(0,8))@cinereserve.local"
    $response = Call-Api POST '/auth/register' '' @{ fullName = "Edge Test $($script:counter)"; email = $email; password = 'EdgeTest-Password-2026!' } $null
    if ($response.Status -ne 200) { throw "Customer registration failed ($($response.Status)): $($response.Error)" }
    return [pscustomobject]@{ Email = $email; Token = $response.Data.token }
}

function Get-AdminToken {
    $login = Call-Api POST '/auth/login' '' @{ email = $AdminEmail; password = $AdminPassword } $null
    if ($login.Status -ne 200) { throw "Admin login failed ($($login.Status)): $($login.Error)" }
    return $login.Data.token
}

function Find-Seat([long]$ShowId, [string]$Row, [int]$Number) {
    $inventory = Call-Api GET "/shows/$ShowId/seats" '' $null $null
    if ($inventory.Status -ne 200) { throw "Seat inventory request failed for show $ShowId." }
    $seat = $inventory.Data | Where-Object { $_.rowLabel -eq $Row -and $_.seatNumber -eq $Number } | Select-Object -First 1
    if (-not $seat) { throw "Could not find $Row$Number for show $ShowId." }
    return $seat
}

function Hold-Seat([long]$ShowId, [long]$SeatId, [string]$Token) {
    return Call-Api POST "/shows/$ShowId/seats/lock" $Token @{ seatIds = @($SeatId) } $null
}

function Create-Booking([long]$ShowId, [long]$SeatId, [string]$Token) {
    $key = [guid]::NewGuid().ToString()
    $response = Call-Api POST '/bookings' $Token @{ showId = $ShowId; seatIds = @($SeatId) } @{ 'Idempotency-Key' = $key }
    if ($response.Status -ne 200) { throw "Booking creation failed ($($response.Status)): $($response.Error)" }
    return $response.Data
}

function Checkout([string]$Reference, [string]$Token, [string]$Scenario) {
    return Call-Api POST "/checkout/bookings/$Reference" $Token @{ scenario = $Scenario } $null
}

function Invoke-EdgeSql([string]$Sql) {
    & $script:docker exec $env:EDGE_TEST_MYSQL_CONTAINER mysql -uroot "-p$MySqlRootPassword" --database=$script:db --batch --skip-column-names -e $Sql
    if ($LASTEXITCODE -ne 0) { throw 'MySQL test fixture command failed.' }
}

function New-TestShow([string]$Token, [datetime]$Start) {
    $Start = $Start.AddDays((Get-Random -Minimum 1 -Maximum 300))
    $dateText = $Start.ToString('yyyy-MM-ddTHH:mm:ss')
    $response = Call-Api POST '/shows' $Token @{ movieId = 1; theatreId = 1; screenId = 1; startsAt = $dateText; standardPricePaise = 25000; premiumPricePaise = 35000; reclinerPricePaise = 50000; active = $true } $null
    if ($response.Status -ne 200) { throw "Test show creation failed ($($response.Status)): $($response.Error)" }
    return $response.Data
}

$adminToken = Get-AdminToken
$show1 = 1L; $show2 = 2L; $show3 = 3L

# 1. Concurrent holds: exactly one customer may hold the same show seat.
$customerA = New-Customer; $customerB = New-Customer; $seat = Find-Seat $show1 'A' 1
$http = [System.Net.Http.HttpClient]::new()
$requests = @()
foreach ($token in @($customerA.Token, $customerB.Token)) {
    $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::Post, "$script:base/shows/$show1/seats/lock")
    $request.Headers.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new('Bearer', $token)
    $request.Content = [System.Net.Http.StringContent]::new((@{ seatIds = @($seat.id) } | ConvertTo-Json -Compress), [Text.Encoding]::UTF8, 'application/json')
    $requests += $request
}
$tasks = @($http.SendAsync($requests[0]), $http.SendAsync($requests[1]))
[Threading.Tasks.Task]::WaitAll([Threading.Tasks.Task[]]$tasks)
$statuses = @([int]$tasks[0].Result.StatusCode, [int]$tasks[1].Result.StatusCode)
$winner = if ($statuses[0] -eq 200) { $customerA } elseif ($statuses[1] -eq 200) { $customerB } else { $null }
if ($winner) { [void](Call-Api DELETE "/shows/$show1/seats/lock" $winner.Token @{ seatIds = @($seat.id) } $null) }
$http.Dispose()
Record-Result 1 'Two customers request the same seat simultaneously' (($statuses | Where-Object { $_ -eq 200 }).Count -eq 1 -and ($statuses | Where-Object { $_ -eq 409 }).Count -eq 1) "HTTP results $($statuses -join ', '); expected one 200 and one 409."

# 2. Capture succeeds, then a test-only MySQL trigger makes confirmation fail; verify refund compensation.
$customer = New-Customer; $seat = Find-Seat $show2 'A' 2; $hold = Hold-Seat $show2 $seat.id $customer.Token; $booking = Create-Booking $show2 $seat.id $customer.Token
Invoke-EdgeSql "CREATE TRIGGER edge_expire_after_charge AFTER UPDATE ON payment_transactions FOR EACH ROW UPDATE bookings SET expires_at='2000-01-01 00:00:00' WHERE reference=NEW.booking_reference AND NEW.type='CHARGE' AND NEW.status='SUCCEEDED' AND OLD.status='INITIATED'"
try { $checkout = Checkout $booking.reference $customer.Token 'SUCCESS' }
finally { Invoke-EdgeSql 'DROP TRIGGER IF EXISTS edge_expire_after_charge' }
$bookingAfter = (Call-Api GET "/bookings/$($booking.reference)" $customer.Token $null $null).Data
$payments = (Call-Api GET "/payments/bookings/$($booking.reference)" $customer.Token $null $null).Data
$hasRefund = @($payments | Where-Object { $_.type -eq 'REFUND' -and $_.status -eq 'SUCCEEDED' }).Count -eq 1
$ticketAttempt = Call-Api GET "/tickets/bookings/$($booking.reference)" $customer.Token $null $null
Record-Result 2 'Payment succeeds but booking confirmation fails' ($checkout.Status -eq 409 -and $bookingAfter.status -eq 'PAYMENT_FAILED' -and $hasRefund -and $ticketAttempt.Status -eq 409) "Checkout HTTP $($checkout.Status); booking $($bookingAfter.status); successful refund=$hasRefund; ticket endpoint HTTP $($ticketAttempt.Status)."

# 3. Declined payment after a live hold must fail booking and free the seat.
$customer = New-Customer; $seat = Find-Seat $show2 'A' 3; $null = Hold-Seat $show2 $seat.id $customer.Token; $booking = Create-Booking $show2 $seat.id $customer.Token
$checkout = Checkout $booking.reference $customer.Token 'FAIL'
$bookingAfter = (Call-Api GET "/bookings/$($booking.reference)" $customer.Token $null $null).Data
$seatAfter = Find-Seat $show2 'A' 3
Record-Result 3 'Payment fails after seats are held' ($checkout.Status -eq 200 -and $bookingAfter.status -eq 'PAYMENT_FAILED' -and $seatAfter.status -eq 'AVAILABLE') "Checkout HTTP $($checkout.Status); booking $($bookingAfter.status); seat $($seatAfter.status)."

# 4. Abandoned pending checkout: expire the hold in MySQL and allow the live expiry workers to process it.
$customer = New-Customer; $seat = Find-Seat $show2 'A' 4; $null = Hold-Seat $show2 $seat.id $customer.Token; $booking = Create-Booking $show2 $seat.id $customer.Token
Invoke-EdgeSql "UPDATE show_seats SET locked_until='2000-01-01 00:00:00' WHERE id=$($seat.id); UPDATE bookings SET expires_at='2000-01-01 00:00:00' WHERE reference='$($booking.reference)'"
Start-Sleep -Seconds 3
$bookingAfter = (Call-Api GET "/bookings/$($booking.reference)" $customer.Token $null $null).Data
$seatAfter = Find-Seat $show2 'A' 4
Record-Result 4 'Customer closes app during pending checkout' ($bookingAfter.status -eq 'EXPIRED' -and $seatAfter.status -eq 'AVAILABLE') "After expiry workers ran: booking $($bookingAfter.status); seat $($seatAfter.status)."

# 5. Admin cancels a show after ticket issuance; process the refund and invalidate the ticket.
$show = New-TestShow $adminToken ((Get-Date).Date.AddDays(15).AddHours(9)); $customer = New-Customer; $seat = Find-Seat $show.id 'A' 1; $null = Hold-Seat $show.id $seat.id $customer.Token; $booking = Create-Booking $show.id $seat.id $customer.Token; $checkout = Checkout $booking.reference $customer.Token 'SUCCESS'
$cancellation = Call-Api POST "/shows/$($show.id)/cancel" $adminToken @{ reason = 'Edge case 5 test cancellation' } $null
$deactivate = Call-Api PUT "/shows/$($show.id)" $adminToken @{ movieId = 1; theatreId = 1; screenId = 1; startsAt = $show.startsAt; standardPricePaise = 25000; premiumPricePaise = 35000; reclinerPricePaise = 50000; active = $false } $null
$repeatCancellation = Call-Api POST "/shows/$($show.id)/cancel" $adminToken @{ reason = 'Repeated edge case 5 request' } $null
$bookingAfter = (Call-Api GET "/bookings/$($booking.reference)" $customer.Token $null $null).Data
$ticketRows = [int]((Invoke-EdgeSql "SELECT COUNT(*) FROM tickets WHERE booking_reference='$($booking.reference)' AND status='VOID'").Trim())
$verificationCode = (Invoke-EdgeSql "SELECT verification_code FROM tickets WHERE booking_reference='$($booking.reference)' LIMIT 1").Trim()
$ticketValidation = Call-Api POST '/tickets/validate' $adminToken @{ verificationCode = $verificationCode } $null
$payments = (Call-Api GET "/payments/bookings/$($booking.reference)" $customer.Token $null $null).Data
$notifications = (Call-Api GET '/notifications' $customer.Token $null $null).Data
$startNotices = @($notifications | Where-Object { $_.eventType -eq 'SHOW_CANCELLED' -and $_.message -like '*was cancelled. Reason:*' }).Count
$refundNotices = @($notifications | Where-Object { $_.eventType -eq 'SHOW_CANCELLED' -and $_.message -like "*cancelled booking $($booking.reference)*" }).Count
$ticketStatus = if ($ticketRows -eq 1) { 'VOID' } else { 'NOT VOID' }
$successfulRefunds = @($payments | Where-Object { $_.type -eq 'REFUND' -and $_.status -eq 'SUCCEEDED' }).Count
$firstEvidence = $cancellation.Data.status -eq 'CANCELLED' -and $cancellation.Data.pendingBookings -eq 0
Record-Result 5 'Show cancellation refunds confirmed bookings and voids tickets' ($checkout.Status -eq 200 -and $cancellation.Status -eq 200 -and $firstEvidence -and $deactivate.Status -eq 409 -and $repeatCancellation.Status -eq 200 -and $bookingAfter.status -eq 'CANCELLED' -and $ticketRows -eq 1 -and $ticketValidation.Status -eq 409 -and $successfulRefunds -eq 1 -and $startNotices -eq 1 -and $refundNotices -eq 1) "Checkout HTTP $($checkout.Status); cancellation HTTP $($cancellation.Status), status $($cancellation.Data.status), pending $($cancellation.Data.pendingBookings); repeat HTTP $($repeatCancellation.Status); old deactivation HTTP $($deactivate.Status); booking $($bookingAfter.status); ticket $ticketStatus, validation HTTP $($ticketValidation.Status); successful refunds $successfulRefunds; cancellation/refund notices $startNotices/$refundNotices."

# 6. A past show must reject seat locking and booking creation.
$pastShow = New-TestShow $adminToken ((Get-Date).Date.AddDays(15).AddHours(12)); Invoke-EdgeSql "UPDATE movie_shows SET starts_at='2000-01-01 00:00:00', ends_at='2000-01-01 02:18:00' WHERE id=$($pastShow.id)"
$customer = New-Customer; $seat = Find-Seat $pastShow.id 'A' 1; $pastHold = Hold-Seat $pastShow.id $seat.id $customer.Token
$pastBooking = Call-Api POST '/bookings' $customer.Token @{ showId = $pastShow.id; seatIds = @($seat.id) } @{ 'Idempotency-Key' = [guid]::NewGuid().ToString() }
Record-Result 6 'Customer tries to book a past show' ($pastHold.Status -eq 400 -and $pastBooking.Status -eq 400) "Seat lock HTTP $($pastHold.Status); booking HTTP $($pastBooking.Status); no booking should be created."

# 7. A seat seen as available is taken by another customer before the first customer locks it.
$customerA = New-Customer; $customerB = New-Customer; $seat = Find-Seat $show3 'B' 1
$seenAvailable = $seat.status -eq 'AVAILABLE'; $take = Hold-Seat $show3 $seat.id $customerB.Token; $staleSelection = Hold-Seat $show3 $seat.id $customerA.Token
Record-Result 7 'Selected seat becomes unavailable before payment' ($seenAvailable -and $take.Status -eq 200 -and $staleSelection.Status -eq 409) "Initially available=$seenAvailable; competing hold HTTP $($take.Status); stale selection HTTP $($staleSelection.Status)."
[void](Call-Api DELETE "/shows/$show3/seats/lock" $customerB.Token @{ seatIds = @($seat.id) } $null)

# 8. Repeating cancellation must not repeat refunds or cancellation notifications.
$show = New-TestShow $adminToken ((Get-Date).Date.AddDays(16).AddHours(9)); $customer = New-Customer; $seat = Find-Seat $show.id 'B' 2; $null = Hold-Seat $show.id $seat.id $customer.Token; $booking = Create-Booking $show.id $seat.id $customer.Token; $checkout = Checkout $booking.reference $customer.Token 'SUCCESS'
$firstCancel = Call-Api POST "/checkout/bookings/$($booking.reference)/cancel" $customer.Token $null $null
$secondCancel = Call-Api POST "/checkout/bookings/$($booking.reference)/cancel" $customer.Token $null $null
$payments = (Call-Api GET "/payments/bookings/$($booking.reference)" $customer.Token $null $null).Data
$ticketAccess = Call-Api GET "/tickets/bookings/$($booking.reference)" $customer.Token $null $null
$voidTickets = [int]((Invoke-EdgeSql "SELECT COUNT(*) FROM tickets WHERE booking_reference='$($booking.reference)' AND status='VOID'").Trim())
$notifications = (Call-Api GET '/notifications' $customer.Token $null $null).Data
$cancelNotices = @($notifications | Where-Object { $_.eventType -eq 'BOOKING_CANCELLED' -and $_.message -like "*$($booking.reference)*" }).Count
Record-Result 8 'Customer cancels an already cancelled booking' ($firstCancel.Status -eq 200 -and $secondCancel.Status -eq 200 -and $secondCancel.Data.message -match 'already cancelled' -and @($payments | Where-Object { $_.type -eq 'REFUND' -and $_.status -eq 'SUCCEEDED' }).Count -eq 1 -and $voidTickets -eq 1 -and $cancelNotices -eq 1 -and $ticketAccess.Status -eq 409) "Cancel requests HTTP $($firstCancel.Status)/$($secondCancel.Status); message='$($secondCancel.Data.message)'; successful refunds $(@($payments | Where-Object { $_.type -eq 'REFUND' -and $_.status -eq 'SUCCEEDED' }).Count); void tickets $voidTickets; cancel notices $cancelNotices; ticket endpoint after cancellation HTTP $($ticketAccess.Status)."

$script:results | Format-Table -Wrap -AutoSize
"TOTAL: $(@($script:results | Where-Object Result -eq 'PASS').Count) passed; $(@($script:results | Where-Object Result -eq 'FAIL').Count) failed."
if (@($script:results | Where-Object Result -eq 'FAIL').Count -gt 0) { exit 1 }
