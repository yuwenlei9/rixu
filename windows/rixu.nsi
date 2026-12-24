; 日序 Windows 安装程序 (NSIS) — per-user 安装，无需管理员
; 数据目录 %LocalAppData%\RixuExp\WebView2 不受安装/卸载影响，覆盖升级保数据
Unicode True
!include "MUI2.nsh"
!include "LogicLib.nsh"

!define APPNAME "日序"
!define APPVER "3.6.19"
!define APPBUILD "30619"
!define PUBLISHER "日序"
!define EXENAME "日序.exe"
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\Rixu"

Name "${APPNAME} ${APPVER}"
OutFile "Rixu-Setup-3.6.19.exe"
InstallDir "$LOCALAPPDATA\Programs\日序"
InstallDirRegKey HKCU "${UNINSTALL_KEY}" "InstallLocation"
RequestExecutionLevel user
SetCompressor /SOLID lzma
Icon "app.ico"
UninstallIcon "app.ico"

VIProductVersion "${APPVER}.${APPBUILD}"
VIAddVersionKey "ProductName" "${APPNAME}"
VIAddVersionKey "FileDescription" "日序 安装程序"
VIAddVersionKey "FileVersion" "${APPVER}.${APPBUILD}"
VIAddVersionKey "ProductVersion" "${APPVER}"
VIAddVersionKey "CompanyName" "${PUBLISHER}"

!define MUI_ICON "app.ico"
!define MUI_UNICON "app.ico"
!define MUI_ABORTWARNING

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_RUN "$INSTDIR\${EXENAME}"
!define MUI_FINISHPAGE_RUN_TEXT "立即运行日序"
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_UNPAGE_FINISH

!insertmacro MUI_LANGUAGE "SimpChinese"

Function .onInit
  ; 若日序正在运行，提示先关闭（覆盖升级需要替换 exe）
  FindWindow $0 "" "日序"
  ${If} $0 != 0
    MessageBox MB_OKCANCEL|MB_ICONEXCLAMATION "检测到日序正在运行。$\n$\n继续安装前请先从托盘退出日序，否则程序文件可能无法更新（数据不受影响）。$\n$\n点“确定”继续安装，点“取消”退出安装。" IDOK continue IDCANCEL abort
    abort:
      Abort
    continue:
  ${EndIf}
FunctionEnd

Section "日序" SecMain
  SetOutPath "$INSTDIR"
  ; 覆盖升级：只替换程序文件，绝不触碰 %LocalAppData%\RixuExp 数据目录
  File /oname=日序.exe "rixu-app.exe"
  File "app.ico"
  ; 离线资源包：字体子集/尤诺素材/壁纸（按需加载，不拖启动）
  SetOutPath "$INSTDIR\assets"
  File /r "assets-pack\*.*"
  SetOutPath "$INSTDIR"

  ; 开始菜单 + 桌面快捷方式（蓝勾图标）
  CreateDirectory "$SMPROGRAMS\日序"
  CreateShortcut "$SMPROGRAMS\日序\日序.lnk" "$INSTDIR\${EXENAME}" "" "$INSTDIR\app.ico"
  CreateShortcut "$SMPROGRAMS\日序\卸载日序.lnk" "$INSTDIR\Uninstall.exe" "" "$INSTDIR\app.ico"
  CreateShortcut "$DESKTOP\日序.lnk" "$INSTDIR\${EXENAME}" "" "$INSTDIR\app.ico"

  ; 卸载程序 + 注册表（添加/删除程序）
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayName" "日序"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayVersion" "${APPVER}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "Publisher" "${PUBLISHER}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayIcon" "$INSTDIR\app.ico"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegStr HKCU "${UNINSTALL_KEY}" "QuietUninstallString" '"$INSTDIR\Uninstall.exe" /S'
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoRepair" 1
  ; 预估大小 KB（exe 约 69MB）
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "EstimatedSize" 105000
SectionEnd

Section "Uninstall"
  Delete "$INSTDIR\${EXENAME}"
  Delete "$INSTDIR\app.ico"
  RMDir /r "$INSTDIR\assets"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"
  Delete "$DESKTOP\日序.lnk"
  Delete "$SMPROGRAMS\日序\日序.lnk"
  Delete "$SMPROGRAMS\日序\卸载日序.lnk"
  RMDir "$SMPROGRAMS\日序"
  DeleteRegKey HKCU "${UNINSTALL_KEY}"
  ; 注意：不删除 %LocalAppData%\RixuExp 用户数据，重装后数据还在
SectionEnd
