# To Do List

Command-line daily task manager written in Java with in-memory storage.

## Requirements
JDK 21

## Run (Windows PowerShell, Windows Terminal)
```powershell
javac -encoding UTF-8 -d out -sourcepath src src/todo/Main.java
chcp 65001
java "-Djdk.console=jdk.internal.le" -cp out todo.Main
```
Data is kept in memory and is lost when the program exits. Dates use the `yyyy-mm-dd` format.

## Behavior check
```powershell
javac -encoding UTF-8 -d out -sourcepath "src;tests" tests/BehaviorCheck.java tests/MutableClock.java
cmd /c "java -cp out BehaviorCheck > out\actual.txt"
$expected = (Get-Content tests\expected-output.txt -Encoding UTF8) -join "`n"
$actual = (Get-Content out\actual.txt -Encoding UTF8) -join "`n"
if ($expected -ceq $actual) { "SAME" } else { "DIFFERENT" }
```
The comparison checks every line, its order and letter case. It must print `SAME`.

## Service and repository checks
```powershell
javac -encoding UTF-8 -d out -sourcepath "src;tests" tests/ServiceChecks.java tests/MutableClock.java
java -cp out ServiceChecks
```
The last line must be `passed: 46, failed: 0`.

## Structure
```
src/todo/
  Main.java            composition root
  cli/                 user interface
  service/             business rules
  repository/          repository interfaces and contracts
  repository/memory/   in-memory implementations
  model/               entities and value objects
tests/                 behavior scenario and service checks
docs/domain/           domain stories and domain model
docs/uml/              UML diagrams (.dot / .mmd sources and images)
docs/report.docx, .pdf report
```
