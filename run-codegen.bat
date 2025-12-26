@echo off
cd ruan-modules\ruan-module-generator
mvn exec:java -Dexec.mainClass=com.ruanzh.dev.CodeGenMain
pause