@echo off
cd /d "d:\project\note\notediary"
gradlew.bat assembleDebug > build_output.txt 2>&1
echo Build completed. Check build_output.txt for details.
