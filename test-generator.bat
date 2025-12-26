@echo off
echo 测试代码生成器...
cd ruan-modules\ruan-module-generator
java -cp "target\classes;C:\Users\Administrator\.m2\repository\com\mybatis-flex\mybatis-flex-codegen\1.11.3\*;C:\Users\Administrator\.m2\repository\com\zaxxer\HikariCP\6.3.3\*;C:\Users\Administrator\.m2\repository\com\mysql\mysql-connector-j\9.4.0\*;C:\Users\Administrator\.m2\repository\org\slf4j\slf4j-api\2.0.17\*;C:\Users\Administrator\.m2\repository\ch\qos\logback\logback-classic\1.5.20\*;C:\Users\Administrator\.m2\repository\ch\qos\logback\logback-core\1.5.20\*;C:\Users\Administrator\.m2\repository\cn\hutool\hutool-all\5.8.41\*;C:\Users\Administrator\.m2\repository\com\jfinal\enjoy\5.1.3\*;..\..\ruan-commons\target\classes" com.ruanzh.dev.CodeGenMain
pause