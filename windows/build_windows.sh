#!/bin/bash
# 日序 Windows 打包：WebView2 宿主单文件 exe + NSIS 安装包
# 前置：.NET 8 SDK（dotnet 在 PATH，或用 DOTNET=/path/to/dotnet 指定）、
#       NSIS（makensis 在 PATH；没有则只出 exe，跳过安装包）
# 用法：bash windows/build_windows.sh [version] [build]
#   例：bash windows/build_windows.sh 3.6.14 30614
# 不传版本则用 csproj / rixu.nsi 里现有的版本号。
set -euo pipefail
cd "$(dirname "$0")"
DOTNET=${DOTNET:-dotnet}
VER=${1:-}; BUILD=${2:-}
if [ -n "$VER" ]; then
  sed -i "s|<Version>.*</Version>|<Version>$VER</Version>|; s|build [0-9.]*|build $VER|" RixuExp/RixuExp.csproj
  sed -i "s|!define APPVER \".*\"|!define APPVER \"$VER\"|; s|OutFile \"Rixu-Setup-.*.exe\"|OutFile \"Rixu-Setup-$VER.exe\"|" rixu.nsi
fi
if [ -n "$VER" ] && [ -n "$BUILD" ]; then
  sed -i "s|<FileVersion>.*</FileVersion>|<FileVersion>$VER.$BUILD</FileVersion>|" RixuExp/RixuExp.csproj
  sed -i "s|!define APPBUILD \".*\"|!define APPBUILD \"$BUILD\"|" rixu.nsi
fi
"$DOTNET" publish RixuExp/RixuExp.csproj -c Release -r win-x64 \
  --self-contained true -o publish --nologo -v q
cp "publish/日序.exe" rixu-app.exe
ls -l rixu-app.exe
if command -v makensis >/dev/null 2>&1; then
  makensis -V2 rixu.nsi
  ls -l Rixu-Setup-*.exe
  sha256sum Rixu-Setup-*.exe
else
  echo "未找到 makensis，跳过 NSIS 安装包（exe 已生成：windows/rixu-app.exe）"
fi
