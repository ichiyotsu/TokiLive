#ifndef PublishDir
#define PublishDir "publish"
#endif

[Setup]
AppId=com.ichiyotsu.tokilive.test
AppName=TokiLiveTest
AppVersion=Test.2
AppPublisher=ichiyotsu
DefaultDirName={autopf}\TokiLiveTest
DisableDirPage=no
DisableProgramGroupPage=yes
OutputBaseFilename=TokiLive-Test.2-Windows-x64-setup
Compression=lzma2
SolidCompression=yes
ArchitecturesAllowed=x64
ArchitecturesInstallIn64BitMode=x64
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
UninstallDisplayIcon={app}\Tokilive.exe
SetupIconFile=..\Tokilive\appicon.ico

[Files]
Source: "{#PublishDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\TokiLiveTest"; Filename: "{app}\Tokilive.exe"

[Run]
Filename: "{app}\Tokilive.exe"; Description: "启动 TokiLiveTest"; Flags: nowait postinstall skipifsilent
