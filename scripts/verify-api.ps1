param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$OutputPath = (Join-Path $PSScriptRoot '../docs/evidence/api-results.json')
)

# Mutates a fresh nine-seed VERIFICATION database through the running API.
# This script never connects to MySQL, reads .env or resets data.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$client = [System.Net.Http.HttpClient]::new()
$records = [System.Collections.Generic.List[object]]::new()
$startedAt = [DateTime]::UtcNow.ToString('o')
$completed = $false

function Assert-Equal($Actual, $Expected, [string]$Description) {
    if ($Actual -ne $Expected) { throw "$Description expected '$Expected', got '$Actual'" }
}

function Invoke-Case([string]$Name, [string]$Method, [string]$Path, [int]$ExpectedStatus, $Body = $null) {
    $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Method), "$BaseUrl$Path")
    if ($null -ne $Body) {
        $request.Content = [System.Net.Http.StringContent]::new(($Body | ConvertTo-Json -Depth 10 -Compress), [System.Text.Encoding]::UTF8, 'application/json')
    }
    try {
        $response = $client.SendAsync($request).GetAwaiter().GetResult()
        try {
            $raw = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            $data = ConvertFrom-Json $raw
            $status = [int]$response.StatusCode
            $records.Add([ordered]@{ name=$Name; method=$Method; path=$Path; request=$Body; expectedStatus=$ExpectedStatus; actualStatus=$status; response=$data })
            Assert-Equal $status $ExpectedStatus $Name
            if ($status -ge 400 -and -not $data.error) { throw "$Name must return an error string" }
            Write-Host "PASS $status $Name"
            return ,$data
        } finally { $response.Dispose() }
    } finally { $request.Dispose() }
}

function New-Booking([string]$Type = 'SMALL', [string]$Date = '2026-12-24', $Nights = 2) {
    return @{ petName='  API Mochi  '; ownerName='  API Owner  '; kennelType=$Type; checkInDate=$Date; nights=$Nights }
}

try {
    $health = Invoke-Case 'Fixed system TODAY' GET /api/health 200
    Assert-Equal $health.today '2026-12-20' 'TODAY'
    $initial = Invoke-Case 'Nine original seeds, ascending ID' GET /api/stays 200
    Assert-Equal $initial.Count 9 'Seed count (use a fresh verification DB)'
    Assert-Equal $initial[0].id 1 'First ID'
    Assert-Equal $initial[8].id 9 'Last ID'
    Assert-Equal $initial[0].checkInDate '2026-12-25' 'Fresh Milo date'
    Assert-Equal $initial[1].status 'BOOKED' 'Fresh Bong status'

    $filtered = Invoke-Case 'Trimmed case-insensitive name filter' GET '/api/stays?petName=%20mILo%20&status=BOOKED' 200
    Assert-Equal $filtered.Count 1 'Filtered count'
    Assert-Equal $filtered[0].petName 'Milo' 'Filtered pet'
    $null = Invoke-Case 'Reject invalid status' GET '/api/stays?status=INVALID' 400
    $capacity = Invoke-Case 'Initial December26 capacity' GET '/api/reports/daily?date=2026-12-26' 200
    Assert-Equal $capacity.capacity.SMALL.used 4 'SMALL used'
    Assert-Equal $capacity.capacity.SMALL.available 0 'SMALL available'
    Assert-Equal $capacity.capacity.LARGE.available 4 'LARGE available'
    $seedRevenue = Invoke-Case 'Completed seed Max revenue' GET '/api/reports/daily?date=2026-12-15' 200
    Assert-Equal $seedRevenue.netRevenue 500000 'Seed net revenue'

    foreach ($date in @('2026-02-31','2026-12-19','2026-2-20','invalid')) {
        $null = Invoke-Case "Reject create date $date" POST /api/stays 400 (New-Booking SMALL $date)
    }
    foreach ($nights in @(0,31,1.5)) {
        $null = Invoke-Case "Reject nights $nights" POST /api/stays 400 (New-Booking SMALL '2026-12-24' $nights)
    }
    $invalidName = New-Booking
    $invalidName.petName = '   '
    $null = Invoke-Case 'Reject blank name' POST /api/stays 400 $invalidName
    $null = Invoke-Case 'Reject invalid kennel type' POST /api/stays 400 (New-Booking MEDIUM)
    $null = Invoke-Case 'Reject fifth SMALL on December26' POST /api/stays 409 (New-Booking SMALL '2026-12-26' 1)
    $large = Invoke-Case 'Create LARGE despite four SMALL' POST /api/stays 201 (New-Booking LARGE '2026-12-26' 1)
    Assert-Equal $large.totalPrice 250000 'LARGE price'
    $created = Invoke-Case 'Create trimmed two-night SMALL' POST /api/stays 201 (New-Booking)
    Assert-Equal $created.petName 'API Mochi' 'Trimmed name'
    Assert-Equal $created.totalPrice 400000 'SMALL price'
    Assert-Equal $created.status 'BOOKED' 'Created status'
    $null = Invoke-Case 'Cancel created stay' POST "/api/stays/$($created.id)/cancel" 200
    $null = Invoke-Case 'Reject repeated cancellation' POST "/api/stays/$($created.id)/cancel" 409
    $null = Invoke-Case 'Reject cancelling completed stay' POST /api/stays/5/cancel 409
    $null = Invoke-Case 'Reject cancelling missing stay' POST /api/stays/999/cancel 404
    $all = Invoke-Case 'Cancellation retains row' GET /api/stays 200
    Assert-Equal $all.Count 11 'Retained row count'
    Assert-Equal ($all | Where-Object id -eq $created.id).status 'CANCELLED' 'Retained cancelled status'

    foreach ($date in @('2026-02-31','2026-12-19','2026-12-25','invalid')) {
        $null = Invoke-Case "Reject new date $date" POST /api/stays/1/reschedule 400 @{newDate=$date}
    }
    $free = Invoke-Case 'Milo five days notice fee0' POST /api/stays/1/reschedule 200 @{newDate='2026-12-29'}
    Assert-Equal $free.fee 0 'Free change'
    Assert-Equal $free.history[0].daysBefore 5 'Five days notice'
    Assert-Equal $free.history[0].performedOn '2026-12-20' 'History system date'
    $null = Invoke-Case 'Milo second change' POST /api/stays/1/reschedule 200 @{newDate='2026-12-30'}
    $null = Invoke-Case 'Reject Milo third change' POST /api/stays/1/reschedule 409 @{newDate='2026-12-31'}
    $history = Invoke-Case 'Persisted ordered Milo history' GET /api/stays/1/history 200
    Assert-Equal $history.Count 2 'Milo history count'
    Assert-Equal $history[1].newDate '2026-12-30' 'Latest history date'
    $bong = Invoke-Case 'Bong two days notice fee15percent' POST /api/stays/2/reschedule 200 @{newDate='2026-12-29'}
    Assert-Equal $bong.fee 90000 'Bong fee'
    $null = Invoke-Case 'Reject moving SMALL into full December26' POST /api/stays/2/reschedule 409 @{newDate='2026-12-26'}
    $bongHistory = Invoke-Case 'Failed change does not add history' GET /api/stays/2/history 200
    Assert-Equal $bongHistory.Count 1 'Atomic history after rejected change'
    $lucky = Invoke-Case 'Lucky same-day notice fee30percent, separate LARGE capacity' POST /api/stays/3/reschedule 200 @{newDate='2026-12-26'}
    Assert-Equal $lucky.fee 150000 'Lucky fee'
    Assert-Equal $lucky.stay.totalFee 150000 'Persisted fee'
    $null = Invoke-Case 'Reject rescheduling cancelled stay' POST /api/stays/4/reschedule 409 @{newDate='2026-12-29'}
    $null = Invoke-Case 'Reject rescheduling completed stay' POST /api/stays/5/reschedule 409 @{newDate='2026-12-29'}
    $null = Invoke-Case 'Reject rescheduling missing stay' POST /api/stays/999/reschedule 404 @{newDate='2026-12-29'}

    $null = Invoke-Case 'Reject unknown loyalty code' POST /api/stays/1/complete 400 @{loyaltyCode='WRONG'}
    $null = Invoke-Case 'Reject PAW10 for one-night stay' POST /api/stays/6/complete 400 @{loyaltyCode='PAW10'}
    $paid = Invoke-Case 'Complete Bong with PAW10 and accrued fee' POST /api/stays/2/complete 200 @{loyaltyCode='PAW10'}
    Assert-Equal $paid.discount 60000 'Bong discount'
    Assert-Equal $paid.finalAmount 630000 'Bong finalAmount'
    $null = Invoke-Case 'Reject cancellation after completion' POST /api/stays/2/cancel 409
    $null = Invoke-Case 'Reject rescheduling after completion' POST /api/stays/2/reschedule 409 @{newDate='2026-12-30'}
    $null = Invoke-Case 'Reject repeated completion' POST /api/stays/2/complete 409 @{}
    $null = Invoke-Case 'Reject completion of cancelled stay' POST /api/stays/4/complete 409 @{}
    $null = Invoke-Case 'Reject completion of missing stay' POST /api/stays/999/complete 404 @{}
    $report = Invoke-Case 'December29 revenue exactly matches Bong' GET '/api/reports/daily?date=2026-12-29' 200
    Assert-Equal $report.completedCount 1 'Completed count'
    Assert-Equal $report.baseRevenue 600000 'Base revenue'
    Assert-Equal $report.totalFees 90000 'Total fees'
    Assert-Equal $report.totalDiscount 60000 'Total discount'
    Assert-Equal $report.netRevenue 630000 'Net revenue'
    $paidLarge = Invoke-Case 'Complete without loyalty code' POST "/api/stays/$($large.id)/complete" 200 @{}
    Assert-Equal $paidLarge.discount 0 'No-code discount'
    Assert-Equal $paidLarge.finalAmount 250000 'No-code amount'
    $capacity = Invoke-Case 'December26 refreshed capacity and revenue' GET '/api/reports/daily?date=2026-12-26' 200
    Assert-Equal $capacity.capacity.SMALL.used 4 'SMALL remains full'
    Assert-Equal $capacity.capacity.LARGE.used 1 'Only Lucky remains booked'
    Assert-Equal $capacity.netRevenue 250000 'Completed LARGE revenue'
    $capStay = Invoke-Case 'Create thirty-night LARGE for discount cap' POST /api/stays 201 (New-Booking LARGE '2027-01-10' 30)
    $capped = Invoke-Case 'PAW10 capped at100000' POST "/api/stays/$($capStay.id)/complete" 200 @{loyaltyCode='PAW10'}
    Assert-Equal $capped.discount 100000 'Discount cap'
    Assert-Equal $capped.finalAmount 7400000 'Capped final amount'
    $empty = Invoke-Case 'Empty date returns zeros' GET '/api/reports/daily?date=2027-02-01' 200
    Assert-Equal $empty.netRevenue 0 'Empty revenue'
    Assert-Equal $empty.completedCount 0 'Empty completed count'
    $null = Invoke-Case 'Reject missing report date' GET /api/reports/daily 400
    foreach ($date in @('','2026-02-31','2026-2-20','invalid')) {
        $null = Invoke-Case "Reject report date $date" GET "/api/reports/daily?date=$date" 400
    }
    $completed = $true
} finally {
    $outputDirectory = Split-Path -Parent $OutputPath
    if ($outputDirectory) { New-Item -ItemType Directory -Force -Path $outputDirectory | Out-Null }
    [ordered]@{ startedAt=$startedAt; finishedAt=[DateTime]::UtcNow.ToString('o'); baseUrl=$BaseUrl; passed=$completed; requestCount=$records.Count; cases=$records.ToArray() } |
        ConvertTo-Json -Depth 20 | Set-Content -LiteralPath $OutputPath -Encoding utf8
    $client.Dispose()
}
Write-Host "Verified $($records.Count) HTTP requests. Evidence: $OutputPath"
