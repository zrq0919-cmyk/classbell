<#
.SYNOPSIS
Build a committed ClassBell revision and update only its named Android Emulator.
.DESCRIPTION
This Windows-only workflow uses official SDK tools, a separate application ID and
preview-only key. It never signs the production package, uninstalls an app, clears
data, sends commands to a phone, or starts a background watcher/service.
#>
[CmdletBinding()]
param(
    [string]$RepoPath,
    [string]$PreviewRoot = 'D:\ClassBellPreview',
    [string]$SdkRoot,
    [string]$JavaHome,
    [string]$AndroidJar,
    [string]$BuildToolsDir,
    [string]$Serial,
    [string]$GitExe,
    [string]$Commit = 'HEAD',
    [switch]$BuildOnly,
    [switch]$Watch,
    [switch]$NoLaunch,
    [ValidateRange(2,60)][int]$PollSeconds = 3
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
if (-not $RepoPath) { $RepoPath = Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) '..' }
$AvdName = 'ClassBellPreview'
$Package = 'cn.rickystudio.classbell.preview'
$Component = "$Package/cn.rickystudio.classbell.Main"
$Alias = 'classbell-preview'
$Password = 'android' # Local emulator-only key; never use this for production.
$Utf8 = New-Object System.Text.UTF8Encoding($false)

function Require-File([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { throw "Missing required tool/file: $Path" }
    return (Resolve-Path -LiteralPath $Path).Path
}
function Require-Directory([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path -PathType Container)) { throw "Missing directory: $Path" }
    return (Resolve-Path -LiteralPath $Path).Path
}
function New-LocalDirectory([string]$Path) {
    [void](New-Item -ItemType Directory -Path $Path -Force)
    return (Resolve-Path -LiteralPath $Path).Path
}
function Is-Under([string]$Child,[string]$Parent) {
    $prefix = $Parent.TrimEnd('\','/') + [IO.Path]::DirectorySeparatorChar
    return $Child.StartsWith($prefix,[StringComparison]::OrdinalIgnoreCase)
}
function Run-Native([string]$Exe,[string[]]$ArgsList) {
    & $Exe @ArgsList
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $([IO.Path]::GetFileName($Exe))" }
}
function Read-Native([string]$Exe,[string[]]$ArgsList) {
    $result = @(& $Exe @ArgsList)
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $([IO.Path]::GetFileName($Exe))" }
    return $result
}
function Read-Revision([string]$Ref) {
    $sha = (Read-Native $Git @('-C',$RepoPath,'rev-parse','--verify',"$Ref^{commit}") | Select-Object -Last 1).Trim()
    if ($sha -notmatch '^[0-9a-f]{40,64}$') { throw 'Could not resolve an unambiguous commit.' }
    return $sha
}
function Find-Git {
    if ($GitExe) { return (Require-File $GitExe) }
    $cmd=Get-Command git.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $paths=@()
    if ($env:ProgramFiles) { $paths += (Join-Path $env:ProgramFiles 'Git\cmd\git.exe') }
    if ($env:LOCALAPPDATA) { $paths += (Join-Path $env:LOCALAPPDATA 'Programs\Git\cmd\git.exe') }
    if ($env:USERPROFILE) { $paths += (Join-Path $env:USERPROFILE '.cache\codex-runtimes\codex-primary-runtime\dependencies\native\git\cmd\git.exe') }
    foreach($path in $paths) { if(Test-Path -LiteralPath $path -PathType Leaf){return (Require-File $path)} }
    throw 'Git for Windows is required. Supply -GitExe if it is not on PATH.'
}
function Find-Java {
    if ($JavaHome) { return (Require-Directory $JavaHome) }
    $candidate = Join-Path $PreviewRoot 'java'
    if (Test-Path -LiteralPath (Join-Path $candidate 'bin\javac.exe')) { return (Require-Directory $candidate) }
    if (Test-Path -LiteralPath $candidate) {
        $children = @(Get-ChildItem -LiteralPath $candidate -Directory | Where-Object {Test-Path -LiteralPath (Join-Path $_.FullName 'bin\javac.exe')})
        if ($children.Count -eq 1) { return $children[0].FullName }
        if ($children.Count -gt 1) { throw 'Multiple local JDKs; specify -JavaHome.' }
    }
    if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) { return (Require-Directory $env:JAVA_HOME) }
    $cmd = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path (Split-Path $cmd.Source -Parent) -Parent) }
    throw 'JDK 21 is required. Supply -JavaHome or install it in PreviewRoot\java.'
}
function Verify-PreviewPackage([string]$Apk) {
    $badging = @(Read-Native $Aapt @('dump','badging',$Apk))
    $line = @($badging | Where-Object {$_ -match '^package: name='})
    if ($line.Count -ne 1 -or $line[0] -notmatch "^package: name='cn\.rickystudio\.classbell\.preview'\s") {
        throw 'Refusing APK: expected the separate ClassBell preview application ID.'
    }
}
function Verify-PreviewDevice([string]$Candidate) {
    if ($Candidate -notmatch '^emulator-[0-9]+$') { throw 'Refusing non-emulator serial.' }
    $devices=@(Read-Native $Adb @('devices','-l'))
    if (@($devices | Where-Object {$_ -match ('^' + [regex]::Escape($Candidate) + '\s+device(?:\s|$)')}).Count -ne 1) { throw "Emulator is not ready: $Candidate" }
    $name = @((Read-Native $Adb @('-s',$Candidate,'emu','avd','name')) | ForEach-Object {$_.Trim()} | Where-Object {$_ -and $_ -ne 'OK'})
    if ($name.Count -ne 1 -or $name[0] -cne $AvdName) { throw "Refusing AVD other than $AvdName." }
    $qemu = (Read-Native $Adb @('-s',$Candidate,'shell','getprop','ro.kernel.qemu') | Out-String).Trim()
    if ($qemu -ne '1') {
        $qemu = (Read-Native $Adb @('-s',$Candidate,'shell','getprop','ro.boot.qemu') | Out-String).Trim()
    }
    if ($qemu -ne '1') { throw 'Refusing device without emulator property.' }
    $boot = (Read-Native $Adb @('-s',$Candidate,'shell','getprop','sys.boot_completed') | Out-String).Trim()
    if ($boot -ne '1') { throw 'Wait for Android emulator to finish booting.' }
}
function Find-PreviewDevice {
    if ($Serial) { Verify-PreviewDevice $Serial; return $Serial }
    $devices=@(Read-Native $Adb @('devices','-l'))
    $found=@()
    foreach ($line in $devices) {
        if ($line -match '^(emulator-[0-9]+)\s+device(?:\s|$)') {
            $candidate = $Matches[1]
            try { Verify-PreviewDevice $candidate; $found += $candidate } catch { Write-Verbose $_.Exception.Message }
        }
    }
    if ($found.Count -ne 1) { throw "Expected exactly one booted AVD named $AvdName. Start it, or specify its verified -Serial." }
    return $found[0]
}
function Ensure-PreviewKey {
    if (Test-Path -LiteralPath $KeyPath -PathType Leaf) { return }
    if (Test-Path -LiteralPath $KeyPath) { throw 'Preview key path is not a file.' }
    if (@(Get-ChildItem -LiteralPath $Artifacts -File -Filter "ClassBell-preview-*.apk").Count) { throw 'Existing preview APKs but the local preview key is missing. Restore the original key; never regenerate it over existing data.' }
    Run-Native $Keytool @('-genkeypair','-storetype','PKCS12','-keystore',$KeyPath,'-storepass',$Password,'-alias',$Alias,'-keypass',$Password,'-dname','CN=ClassBell PC Preview only','-keyalg','RSA','-keysize','2048','-validity','3650') | Out-Host
    if (-not (Test-Path -LiteralPath $KeyPath -PathType Leaf)) { throw 'Preview key was not created.' }
}
function Build-Revision([string]$Sha) {
    $artifact = Join-Path $Artifacts "ClassBell-preview-$Sha.apk"
    if (Test-Path -LiteralPath $artifact -PathType Leaf) {
        Ensure-PreviewKey
        Verify-PreviewPackage $artifact
        Run-Native $Apksigner @('verify','--verbose',$artifact) | Out-Host
        Write-Host "Reuse verified APK: $artifact"
        return $artifact
    }
    $run = New-LocalDirectory (Join-Path $Runs ([guid]::NewGuid().ToString('N')))
    try {
        $zip = Join-Path $run 'source.zip'
        $source = New-LocalDirectory (Join-Path $run 'source')
        $gen = New-LocalDirectory (Join-Path $run 'gen')
        $classes = New-LocalDirectory (Join-Path $run 'classes')
        $dex = New-LocalDirectory (Join-Path $run 'dex')
        Run-Native $Git @('-C',$RepoPath,'archive','--format=zip',"--output=$zip",$Sha) | Out-Host
        Expand-Archive -LiteralPath $zip -DestinationPath $source
        $sourceManifest = Require-File (Join-Path $source 'AndroidManifest.xml')
        [xml]$manifest = [IO.File]::ReadAllText($sourceManifest)
        if ($manifest.manifest.package -cne 'cn.rickystudio.classbell.probe') { throw 'Unexpected source package; refusing to build.' }
        $ns='http://schemas.android.com/apk/res/android'
        [void]$manifest.manifest.application.SetAttribute('label',$ns,'课铃预览')
        [void]$manifest.manifest.application.SetAttribute('debuggable',$ns,'true')
        $previewManifest = Join-Path $run 'AndroidManifest.xml'
        $manifest.Save($previewManifest)

        $compiled = Join-Path $run 'compiled.zip'
        $unsigned = Join-Path $run 'unsigned.apk'
        $aligned = Join-Path $run 'aligned.apk'
        $signed = Join-Path $run 'signed.apk'
        Run-Native $Aapt2 @('compile','--dir',(Join-Path $source 'res'),'-o',$compiled) | Out-Host
        Run-Native $Aapt2 @('link','-I',$AndroidJar,'--manifest',$previewManifest,'--rename-manifest-package',$Package,'--custom-package','cn.rickystudio.classbell.probe','--java',$gen,'--min-sdk-version','26','--target-sdk-version','36','-o',$unsigned,$compiled) | Out-Host
        Verify-PreviewPackage $unsigned
        $javaFiles=@(Get-ChildItem -LiteralPath (Join-Path $source 'src'),$gen -Recurse -File -Filter '*.java')
        if ($javaFiles.Count -eq 0) { throw 'No Java sources generated.' }
        $argFile=Join-Path $run 'javac-files.txt'
        [IO.File]::WriteAllLines($argFile,[string[]]@($javaFiles | ForEach-Object {'"' + $_.FullName.Replace('\','/') + '"'}),$Utf8)
        $bootClass="$LambdaStubs;$AndroidJar"
        Run-Native $Javac @('-source','8','-target','8','-bootclasspath',$bootClass,'-encoding','UTF-8','-classpath',$AndroidJar,'-d',$classes,"@$argFile") | Out-Host
        $classesJar=Join-Path $run 'classes.jar'
        Run-Native $Jar @('--create','--file',$classesJar,'-C',$classes,'.') | Out-Host
        Run-Native $D8 @('--lib',$AndroidJar,'--min-api','26','--output',$dex,$classesJar) | Out-Host
        $dexFiles=@(Get-ChildItem -LiteralPath $dex -File -Filter 'classes*.dex')
        if ($dexFiles.Count -eq 0) { throw 'D8 generated no classes.dex.' }
        Add-Type -AssemblyName System.IO.Compression
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $archive=[IO.Compression.ZipFile]::Open($unsigned,[IO.Compression.ZipArchiveMode]::Update)
        try {
            foreach ($file in $dexFiles) {
                if ($archive.GetEntry($file.Name)) { throw "Duplicate dex entry: $($file.Name)" }
                [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,$file.FullName,$file.Name,[IO.Compression.CompressionLevel]::NoCompression)
            }
        } finally { $archive.Dispose() }
        Run-Native $Zipalign @('-f','-p','4',$unsigned,$aligned) | Out-Host
        Run-Native $Zipalign @('-c','-p','4',$aligned) | Out-Host
        Ensure-PreviewKey
        Run-Native $Apksigner @('sign','--ks',$KeyPath,'--ks-key-alias',$Alias,'--ks-pass',"pass:$Password",'--key-pass',"pass:$Password",'--out',$signed,$aligned) | Out-Host
        Run-Native $Apksigner @('verify','--verbose',$signed) | Out-Host
        Verify-PreviewPackage $signed
        Copy-Item -LiteralPath $signed -Destination $artifact
        Write-Host "APK: $artifact"
        # Avoid lazy PowerShell module imports in a long-running hidden watcher.
        $stream=[IO.File]::OpenRead($artifact); $sha256=[Security.Cryptography.SHA256]::Create()
        try { $digest=[BitConverter]::ToString($sha256.ComputeHash($stream)).Replace('-','') }
        finally { $sha256.Dispose(); $stream.Dispose() }
        Write-Host "SHA256: $digest"
        return $artifact
    } finally {
        # Delete only this freshly-created run directory, never any project or key.
        if (Test-Path -LiteralPath $run -PathType Container) {
            $actual=(Resolve-Path -LiteralPath $run).Path
            if ((Is-Under $actual $Runs) -and (Split-Path $actual -Parent) -eq $Runs -and (Split-Path $actual -Leaf) -match '^[0-9a-f]{32}$') {
                Remove-Item -LiteralPath $actual -Recurse -Force
            } else { Write-Warning "Unexpected cleanup path; retained $actual" }
        }
    }
}
function Deploy-Preview([string]$Apk) {
    Verify-PreviewPackage $Apk
    $target=Find-PreviewDevice
    Verify-PreviewDevice $target
    Write-Host "Installing to verified $AvdName ($target), preserving application data."
    $result=@(Read-Native $Adb @('-s',$target,'install','-r','-d',$Apk))
    $result | Out-Host
    if (@($result | Where-Object {$_.Trim() -ceq 'Success'}).Count -ne 1) { throw 'ADB did not confirm a successful install; no uninstall or clear was attempted.' }
    Verify-PreviewDevice $target
    $pm=@(Read-Native $Adb @('-s',$target,'shell','pm','path',$Package))
    if (@($pm | Where-Object {$_ -match '^package:'}).Count -lt 1) { throw 'Preview package not confirmed after installation.' }
    if (-not $NoLaunch) { Run-Native $Adb @('-s',$target,'shell','am','start','-W','-n',$Component) | Out-Host }
}
if ($Watch -and $Commit -cne 'HEAD') { throw '-Watch only follows HEAD, not a fixed commit.' }
if ($Serial -and $Serial -notmatch '^emulator-[0-9]+$') { throw 'Only official emulator serials are allowed.' }
$RepoPath=Require-Directory $RepoPath
$Git=Find-Git
$top=(Read-Native $Git @('-C',$RepoPath,'rev-parse','--show-toplevel') | Select-Object -Last 1).Trim()
$RepoPath=Require-Directory $top
$PreviewRoot=New-LocalDirectory $PreviewRoot
if ($PreviewRoot -eq $RepoPath -or (Is-Under $PreviewRoot $RepoPath)) { throw 'PreviewRoot must be outside the source repository.' }
$ancestor=Get-Item -LiteralPath $PreviewRoot
while($null -ne $ancestor) {
    if(Test-Path -LiteralPath (Join-Path $ancestor.FullName '.git')) { throw 'PreviewRoot must not be inside any Git checkout.' }
    $ancestor=$ancestor.Parent
}
$Runs=New-LocalDirectory (Join-Path $PreviewRoot 'runs')
$Artifacts=New-LocalDirectory (Join-Path $PreviewRoot 'artifacts')
$keys=New-LocalDirectory (Join-Path $PreviewRoot 'keys')
$KeyPath=Join-Path $keys 'classbell-pc-preview.p12'
if (-not $SdkRoot) { $SdkRoot=Join-Path $PreviewRoot 'sdk' }
if (-not $AndroidJar) { $AndroidJar=Join-Path $SdkRoot 'platforms\android-36\android.jar' }
if (-not $BuildToolsDir) { $BuildToolsDir=Join-Path $SdkRoot 'build-tools\36.0.0' }
$AndroidJar=Require-File $AndroidJar
$BuildToolsDir=Require-Directory $BuildToolsDir
$Aapt=Require-File (Join-Path $BuildToolsDir 'aapt.exe')
$Aapt2=Require-File (Join-Path $BuildToolsDir 'aapt2.exe')
$D8=Require-File (Join-Path $BuildToolsDir 'd8.bat')
$Zipalign=Require-File (Join-Path $BuildToolsDir 'zipalign.exe')
$Apksigner=Require-File (Join-Path $BuildToolsDir 'apksigner.bat')
$LambdaStubs=Require-File (Join-Path $BuildToolsDir 'core-lambda-stubs.jar')
$JavaHome=Find-Java
$env:JAVA_HOME=$JavaHome
$env:Path=(Join-Path $JavaHome 'bin')+';'+$env:Path
$Javac=Require-File (Join-Path $JavaHome 'bin\javac.exe')
$Jar=Require-File (Join-Path $JavaHome 'bin\jar.exe')
$Keytool=Require-File (Join-Path $JavaHome 'bin\keytool.exe')
if (-not $BuildOnly) { $Adb=Require-File (Join-Path $SdkRoot 'platform-tools\adb.exe') }

# Exclusive lock prevents simultaneous preview key creation / installs by two watchers.
$lockPath=Join-Path $PreviewRoot 'preview.lock'
try { $lock=[IO.File]::Open($lockPath,[IO.FileMode]::OpenOrCreate,[IO.FileAccess]::ReadWrite,[IO.FileShare]::None) }
catch { throw 'Another ClassBell preview build/watcher is already running.' }
try {
    if (-not $Watch) {
        if (-not $BuildOnly) { [void](Find-PreviewDevice) }
        $sha=Read-Revision $Commit
        $apk=Build-Revision $sha
        if (-not $BuildOnly) { Deploy-Preview $apk }
    } else {
        Write-Host "Watching committed HEAD at $RepoPath every $PollSeconds seconds. Ctrl+C stops."
        $lastSuccess=''; $lastAttempt=''; $retryAfter=[DateTime]::MinValue
        while ($true) {
            try {
                $dirty=@(Read-Native $Git @('-C',$RepoPath,'status','--porcelain'))
                if ($dirty.Count -eq 0) {
                    $sha=Read-Revision 'HEAD'
                    if ($sha -ne $lastSuccess -and ($sha -ne $lastAttempt -or [DateTime]::UtcNow -ge $retryAfter)) {
                        $lastAttempt=$sha
                        $apk=Build-Revision $sha
                        # Do not deploy an older snapshot if a newer commit arrived or
                        # an editor is still making changes during this compilation.
                        $latest=Read-Revision 'HEAD'
                        $dirtyAfter=@(Read-Native $Git @('-C',$RepoPath,'status','--porcelain'))
                        if ($sha -ne $latest -or $dirtyAfter.Count -ne 0) { continue }
                        if (-not $BuildOnly) { Deploy-Preview $apk }
                        $lastSuccess=$sha
                        Write-Host "Preview updated: $sha"
                    }
                } else { Write-Verbose 'Uncommitted changes: waiting for a committed revision.' }
            } catch { $retryAfter=[DateTime]::UtcNow.AddSeconds(30); Write-Warning $_.Exception.Message }
            Start-Sleep -Seconds $PollSeconds
        }
    }
} finally { $lock.Dispose() }