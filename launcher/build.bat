@echo off
rem Rebuilds Dawaa.exe with the C# compiler that ships with Windows.
"%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:exe /out:"%~dp0..\Dawaa.exe" "%~dp0DawaaLauncher.cs"
