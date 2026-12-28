<#
.SYNOPSIS
    Chạy test cho các service Renti, lưu log vào tests/logs/<ngày_giờ>/.

.EXAMPLE
    .\tests\run-all-tests.ps1
    .\tests\run-all-tests.ps1 -Services identity-service,gateway
    .\tests\run-all-tests.ps1 -FailFast

.NOTES
    -Services chạy đúng các service được liệt kê, theo thứ tự chuẩn bên dưới.
    Nếu vừa sửa common-security, nhớ đưa nó vào danh sách để cài lại vào ~/.m2.
#>
[CmdletBinding()]
param(
    [string[]] $Services,
    [switch] $FailFast
)

$root = Split-Path -Parent $PSScriptRoot
$servicesDir = Join-Path $root 'services'

# Thứ tự chạy. common-security dùng 'install' vì các service khác cần jar của nó trong ~/.m2
$allServices = @(
    [pscustomobject]@{ Name = 'common-security';      Goal = 'install'; NeedsDocker = $false }
    [pscustomobject]@{ Name = 'identity-service';     Goal = 'test';    NeedsDocker = $true  }
    [pscustomobject]@{ Name = 'gateway';              Goal = 'test';    NeedsDocker = $false }
    [pscustomobject]@{ Name = 'house-service';        Goal = 'test';    NeedsDocker = $true  }
    [pscustomobject]@{ Name = 'contract-service';     Goal = 'test';    NeedsDocker = $true  }
    [pscustomobject]@{ Name = 'payment-service';      Goal = 'test';    NeedsDocker = $true  }
    [pscustomobject]@{ Name = 'notification-service'; Goal = 'test';    NeedsDocker = $true  }
)

if ($Services) {
    $unknown = $Services | Where-Object { $_ -notin $allServices.Name }
    if ($unknown) {
        Write-Host "Không có service: $($unknown -join ', ')" -ForegroundColor Red
        Write-Host "Các tên hợp lệ: $($allServices.Name -join ', ')"
        exit 2
    }
    $selected = $allServices | Where-Object { $_.Name -in $Services }
} else {
    $selected = $allServices
}

# Testcontainers cần Docker: báo ngay thay vì để từng service hỏng sau cả phút chờ
if ($selected | Where-Object NeedsDocker) {
    $dockerOk = $false
    try {
        docker info *> $null
        $dockerOk = ($LASTEXITCODE -eq 0)
    } catch {
        $dockerOk = $false
    }
    if (-not $dockerOk) {
        Write-Host 'Docker chưa chạy hoặc chưa cài. Hãy mở Docker Desktop rồi chạy lại.' -ForegroundColor Red
        exit 2
    }
}

$runDir = Join-Path $PSScriptRoot ('logs\' + (Get-Date -Format 'yyyy-MM-dd_HH-mm-ss'))
New-Item -ItemType Directory -Path $runDir -Force | Out-Null

$summaryPattern = '^\[(?:INFO|WARNING|ERROR)\] Tests run: (\d+), Failures: (\d+), Errors: (\d+), Skipped: (\d+)\s*$'
$results = @()
$total = $selected.Count
$index = 0
$started = Get-Date

foreach ($svc in $selected) {
    $index++
    $dir = Join-Path $servicesDir $svc.Name
    $mvnw = Join-Path $dir 'mvnw.cmd'
    $log = Join-Path $runDir "$($svc.Name).log"
    $errLog = Join-Path $runDir "$($svc.Name).stderr.log"

    Write-Host ('[{0}/{1}] {2,-22} ' -f $index, $total, $svc.Name) -NoNewline

    if (-not (Test-Path $mvnw)) {
        Write-Host 'BỎ QUA  (không thấy mvnw.cmd)' -ForegroundColor Yellow
        $results += [pscustomobject]@{ Service = $svc.Name; Status = 'SKIP'; Tests = '-'; Failures = '-'; Errors = '-'; Skipped = '-'; Time = '-' }
        continue
    }

    $watch = [Diagnostics.Stopwatch]::StartNew()
    $process = Start-Process -FilePath $mvnw -ArgumentList '-B', '-ntp', $svc.Goal `
        -WorkingDirectory $dir -RedirectStandardOutput $log -RedirectStandardError $errLog `
        -NoNewWindow -PassThru
    $null = $process.Handle   # Giữ handle để đọc được ExitCode sau khi tiến trình kết thúc
    $process.WaitForExit()
    $watch.Stop()
    $exitCode = $process.ExitCode
    $elapsed = '{0:mm\:ss}' -f $watch.Elapsed

    if ((Test-Path $errLog) -and (Get-Item $errLog).Length -eq 0) {
        Remove-Item $errLog
    }

    $summary = Select-String -Path $log -Pattern $summaryPattern | Select-Object -Last 1
    if ($summary) {
        $g = $summary.Matches[0].Groups
        $tests, $failures, $errors, $skipped = $g[1].Value, $g[2].Value, $g[3].Value, $g[4].Value
    } else {
        $tests, $failures, $errors, $skipped = '-', '-', '-', '-'
    }

    if ($exitCode -eq 0) {
        Write-Host ("PASS    {0} test ({1})" -f $tests, $elapsed) -ForegroundColor Green
        $status = 'PASS'
    } else {
        $status = if (Select-String -Path $log -Pattern 'COMPILATION ERROR' -Quiet) { 'COMPILE' } else { 'FAIL' }
        Write-Host ("{0,-7} {1} test, {2} failures, {3} errors ({4})" -f $status, $tests, $failures, $errors, $elapsed) -ForegroundColor Red

        # Nguyên nhân gốc thường là dòng "Caused by" cuối cùng; không có thì lấy vài dòng [ERROR] đầu tiên
        $cause = Select-String -Path $log -Pattern '^Caused by: ' | Select-Object -Last 1
        $hints = if ($cause) { @($cause.Line) } else {
            Select-String -Path $log -Pattern '^\[ERROR\] \S' | Select-Object -First 5 | ForEach-Object { $_.Line }
        }
        foreach ($line in $hints) {
            $short = if ($line.Length -gt 220) { $line.Substring(0, 220) + '...' } else { $line }
            Write-Host "        $short" -ForegroundColor DarkGray
        }
        Write-Host "        Log: $log" -ForegroundColor DarkGray
    }

    $results += [pscustomobject]@{
        Service = $svc.Name; Status = $status; Tests = $tests; Failures = $failures
        Errors = $errors; Skipped = $skipped; Time = $elapsed
    }

    if ($exitCode -ne 0 -and $svc.Name -eq 'common-security') {
        Write-Host 'Dừng: common-security hỏng thì các service phía sau không biên dịch được.' -ForegroundColor Red
        break
    }
    if ($exitCode -ne 0 -and $FailFast) {
        Write-Host 'Dừng vì -FailFast.' -ForegroundColor Red
        break
    }
}

$totalTime = '{0:mm\:ss}' -f ((Get-Date) - $started)
Write-Host ''
$results | Format-Table -AutoSize | Out-String | Write-Host

$failed = @($results | Where-Object { $_.Status -in 'FAIL', 'COMPILE' })
$passedTests = ($results | Where-Object { $_.Tests -match '^\d+$' } | Measure-Object -Property Tests -Sum).Sum
if ($failed.Count -eq 0) {
    Write-Host ("TẤT CẢ ĐỀU QUA: {0} test, {1} service, {2}" -f $passedTests, $results.Count, $totalTime) -ForegroundColor Green
} else {
    Write-Host ("{0}/{1} service hỏng: {2} ({3})" -f $failed.Count, $results.Count, ($failed.Service -join ', '), $totalTime) -ForegroundColor Red
}
Write-Host "Log đầy đủ: $runDir"

exit $(if ($failed.Count -eq 0) { 0 } else { 1 })