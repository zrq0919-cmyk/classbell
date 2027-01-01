# Local, no emulator or physical phone commands are sent: source functions are
# evaluated under a mocked adb/aapt transport to verify the destination boundary.
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$scriptFile=Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) '..\tools\preview-windows.ps1'
$tokens=$null;$errors=$null
$ast=[System.Management.Automation.Language.Parser]::ParseFile($scriptFile,[ref]$tokens,[ref]$errors)
if($errors.Count){throw ($errors|Out-String)}
$src=[IO.File]::ReadAllText((Resolve-Path $scriptFile).Path)
$names=@('Verify-PreviewPackage','Verify-PreviewDevice','Find-PreviewDevice','Deploy-Preview')
foreach($node in $ast.FindAll({param($n) $n -is [System.Management.Automation.Language.FunctionDefinitionAst]},$true)){
    if($names -contains $node.Name){. ([scriptblock]::Create($node.Extent.Text))}
}
$AvdName='ClassBellPreview';$Package='cn.rickystudio.classbell.preview';$Component="$Package/cn.rickystudio.classbell.Main"
$Adb='mock-adb';$Aapt='mock-aapt';$Serial='';$NoLaunch=$false
$script:devices=@()
$script:names=@{}
$script:qemu=@{}
$script:boot=@{}
$script:apkId=$Package
$script:installResult='Success'
$script:log=New-Object 'System.Collections.Generic.List[string]'
$script:checks=0
function Read-Native([string]$Exe,[string[]]$ArgsList){
    $script:log.Add("$Exe $($ArgsList -join ' ')")
    if($Exe -eq $Aapt){return "package: name='$script:apkId' versionCode='43'"}
    if($ArgsList[0] -eq 'devices'){return $script:devices}
    if($ArgsList[0] -ne '-s'){throw 'Unqualified adb invocation'}
    $serial=$ArgsList[1]
    if($ArgsList[2] -eq 'emu'){return @($script:names[$serial],'OK')}
    if($ArgsList[2] -eq 'install'){return @('Performing Streamed Install',$script:installResult)}
    if($ArgsList[2] -eq 'shell' -and $ArgsList[3] -eq 'getprop'){
        if($ArgsList[4] -eq 'sys.boot_completed'){return $script:boot[$serial]}
        return $script:qemu[$serial]
    }
    if($ArgsList[2] -eq 'shell' -and $ArgsList[3] -eq 'pm'){return 'package:/data/app/mock/base.apk'}
    throw "Unexpected mocked command $($ArgsList -join ' ')"
}
function Run-Native([string]$Exe,[string[]]$ArgsList){$script:log.Add("$Exe $($ArgsList -join ' ')")}
function Check([bool]$Condition,[string]$Why){$script:checks++;if(!$Condition){throw $Why}}
function Refuses([scriptblock]$Action,[string]$Why){$denied=$false;try{& $Action | Out-Null}catch{$denied=$true};Check $denied $Why}
function Reset-Log{$script:log.Clear()}
$script:devices=@('List of devices attached','PHONE123 device usb:1')
Refuses {Find-PreviewDevice} 'No physical-device fallback'
Check (($script:log -join '|') -notmatch '-s PHONE123') 'Physical phone never queried by serial'
Reset-Log
Refuses {Verify-PreviewDevice 'PHONE123'} 'Explicit physical serial rejected'
Check ($script:log.Count -eq 0) 'Explicit physical serial rejected before adb'
$script:devices+=@('emulator-5554 device product:sdk','emulator-5556 device product:sdk')
$script:names=@{'emulator-5554'='ClassBellPreview';'emulator-5556'='OtherAVD'}
$script:qemu=@{'emulator-5554'='1';'emulator-5556'='1'}
$script:boot=@{'emulator-5554'='1';'emulator-5556'='1'}
Check ((Find-PreviewDevice) -ceq 'emulator-5554') 'Only exact AVD selected'
Reset-Log
Deploy-Preview 'test.apk'
$joined=$script:log -join '|'
Check ($joined -match 'mock-adb -s emulator-5554 install -r -d test.apk') 'Update preserves data, permits preview rollback'
Check ($joined -match 'mock-adb -s emulator-5554 shell am start -W -n cn.rickystudio.classbell.preview/cn.rickystudio.classbell.Main') 'Launch is explicit preview component'
Check ($joined -notmatch '(?:uninstall|pm clear|-s PHONE123|-s emulator-5556 install)') 'Nothing destructive or outside target'
Reset-Log
$script:apkId='cn.rickystudio.classbell.probe'
Refuses {Deploy-Preview 'wrong.apk'} 'Production package rejected'
Check (($script:log -join '|') -notmatch 'mock-adb') 'Wrong package rejected before ADB'
$script:apkId=$Package
$script:boot['emulator-5554']='0'
Refuses {Find-PreviewDevice} 'Boot incomplete'
$script:boot['emulator-5554']='1';$script:qemu['emulator-5554']='0'
Refuses {Find-PreviewDevice} 'Emulator property missing'
$script:qemu['emulator-5554']='1';$script:names['emulator-5556']='ClassBellPreview'
Refuses {Find-PreviewDevice} 'Ambiguous emulator requires a serial'
$script:names['emulator-5556']='OtherAVD'
$Serial='emulator-5556'
Refuses {Find-PreviewDevice} 'Explicit but wrong AVD refused'
$Serial='';Reset-Log;$script:installResult='Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]'
Refuses {Deploy-Preview 'test.apk'} 'Install failure detected'
Check (($script:log -join '|') -notmatch 'am start|uninstall|pm clear') 'Failed install leaves prior app untouched'
$script:installResult='Success';$NoLaunch=$true;Reset-Log
Deploy-Preview 'test.apk'
Check (($script:log -join '|') -notmatch 'am start') 'Optional no launch'
Check ($src.Contains("'archive','--format=zip'") -and $src.Contains("'status','--porcelain'") -and $src.Contains('$dirtyAfter.Count -ne 0')) 'Committed snapshot only; no partial-edit deploy'
Check ($src.Contains("AddSeconds(30)") -and !$src.Contains('Start-Process')) 'Watcher backs off; never starts devices'
Write-Host "Preview workflow: $script:checks safety checks passed without real ADB"