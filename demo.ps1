#Requires -Version 7.0
param([switch]$IncludeExpiry)

$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080/api'

function Invoke-TicketRequest($method, $path, $expected, $body = $null) {
    $options = @{
        Method = $method
        Uri = "$base/$path"
        TimeoutSec = 20
        SkipHttpErrorCheck = $true
    }
    if ($null -ne $body) {
        $options.ContentType = 'application/json'
        $options.Body = ConvertTo-Json -InputObject $body -Depth 6
    }
    $response = Invoke-WebRequest @options
    $actual = [int]$response.StatusCode
    Write-Host "$method $path  expected $expected  received $actual"
    if ($actual -ne $expected) { throw "Unexpected HTTP response: $($response.Content)" }
    ConvertFrom-Json -InputObject $response.Content -NoEnumerate
}

function Assert-Demo($condition, $message) {
    if (-not $condition) { throw "Check failed: $message" }
    Write-Host "PASS  $message" -ForegroundColor Green
}

function Test-DemoSeats($expected) {
    $inventory = Invoke-TicketRequest GET "$eventPath/seats" 200
    $selected = @($inventory | Where-Object { $_.label -in @('A1','B2') })
    $matching = @($selected | Where-Object { $_.status -eq $expected })
    $labels = ($matching.label | Sort-Object) -join ','
    Assert-Demo ($inventory.Count -eq 6 -and $labels -eq 'A1,B2') "A1 and B2 are $expected"
}

$runId = [guid]::NewGuid().ToString()
$customer = Invoke-TicketRequest POST customers 201 @{
    name = 'Demo Customer'
    email = "demo-$runId@example.com"
}
$venue = Invoke-TicketRequest POST venues 201 @{
    name = "Demo Hall $runId"
    rows = 2
    seatsPerRow = 3
}
$event = Invoke-TicketRequest POST events 201 @{
    venueId = $venue.id
    title = "Demo Concert $runId"
    startsAt = [DateTime]::UtcNow.AddDays(7).ToString('yyyy-MM-ddTHH:mm:ssZ')
    price = 500
}
$eventPath = "events/$($event.id)"
$historyPath = "customers/$($customer.id)/bookings"
$search = Invoke-TicketRequest GET "events?q=$runId" 200
Assert-Demo ($search.content.id -contains $event.id) 'Search finds the new event'
Test-DemoSeats AVAILABLE

$request = @{
    customerId = $customer.id
    requestId = [guid]::NewGuid().ToString()
    seats = @('A1','B2')
}
$hold = Invoke-TicketRequest POST "$eventPath/reservations" 200 $request
Assert-Demo ($hold.id -and $hold.status -eq 'RESERVED' -and $hold.total -eq 1000) 'RESERVED with total 1000'
Test-DemoSeats RESERVED

$retry = Invoke-TicketRequest POST "$eventPath/reservations" 200 $request
Assert-Demo ($retry.id -eq $hold.id) 'Retry returned the original booking'
$conflict = Invoke-TicketRequest POST "$eventPath/reservations" 409 @{
    customerId = $customer.id
    requestId = [guid]::NewGuid().ToString()
    seats = @('A1','A2')
}
$inventory = Invoke-TicketRequest GET "$eventPath/seats" 200
$a2 = $inventory | Where-Object { $_.label -eq 'A2' }
Assert-Demo ($a2.status -eq 'AVAILABLE') 'Conflicting request left A2 available'

$bookingPath = "$eventPath/bookings/$($hold.id)"
$confirmed = Invoke-TicketRequest POST "$bookingPath/confirm" 200 @{
    customerId = $customer.id
    paymentSuccessful = $true
}
Assert-Demo ($confirmed.status -eq 'CONFIRMED') 'CONFIRMED with simulated payment'
Test-DemoSeats BOOKED
$cancelled = Invoke-TicketRequest POST "$bookingPath/cancel" 200 @{ customerId = $customer.id }
Assert-Demo ($cancelled.status -eq 'CANCELLED') 'CANCELLED'
Test-DemoSeats AVAILABLE

$request.requestId = [guid]::NewGuid().ToString()
$second = Invoke-TicketRequest POST "$eventPath/reservations" 200 $request
Assert-Demo ($second.id -ne $hold.id -and $second.status -eq 'RESERVED') 'Released seats can be reserved again'
$failed = Invoke-TicketRequest POST "$eventPath/bookings/$($second.id)/confirm" 200 @{
    customerId = $customer.id
    paymentSuccessful = $false
}
Assert-Demo ($failed.status -eq 'PAYMENT_FAILED') 'PAYMENT_FAILED'
Test-DemoSeats AVAILABLE

if ($IncludeExpiry) {
    $request.requestId = [guid]::NewGuid().ToString()
    $pending = Invoke-TicketRequest POST "$eventPath/reservations" 200 $request
    Assert-Demo ($pending.status -eq 'RESERVED') 'Fresh reservation for expiry check'
    $expires = [DateTimeOffset]$pending.expiresAt
    $wait = [Math]::Max(1, [Math]::Ceiling(($expires - [DateTimeOffset]::UtcNow).TotalSeconds) + 1)
    Write-Host "Waiting $wait seconds for the hold to expire"
    Start-Sleep -Seconds $wait
    Test-DemoSeats AVAILABLE
    $history = Invoke-TicketRequest GET $historyPath 200
    $expired = $history | Where-Object { $_.id -eq $pending.id }
    Assert-Demo ($expired.status -eq 'EXPIRED') 'EXPIRED after availability check'
}

$history = Invoke-TicketRequest GET $historyPath 200
$expectedCount = if ($IncludeExpiry) { 3 } else { 2 }
$original = $history | Where-Object { $_.id -eq $hold.id }
$unpaid = $history | Where-Object { $_.id -eq $second.id }
Assert-Demo ($history.Count -eq $expectedCount -and $original.status -eq 'CANCELLED' -and $unpaid.status -eq 'PAYMENT_FAILED') 'History has the expected bookings and statuses'
$history | Format-Table eventId, status, total, seats
Write-Host 'DEMO PASSED' -ForegroundColor Green
