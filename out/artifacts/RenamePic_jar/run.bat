@echo off
java ^
  --module-path "C:\Users\User\Desktop\openjfx-21.0.8_windows-x64_bin-sdk\javafx-sdk-21.0.8\lib" ^
  --add-modules javafx.controls,javafx.fxml ^
  -jar RenamePic.jar
pause