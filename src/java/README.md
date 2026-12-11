# Тренажёр подготовки спасателей на Java

JDK 21, Apache Maven 3.9.16, PostgreSQL 16, драйвер pgJDBC 42.7.15.
Maven загружает зависимости из `pom.xml`. Команды ниже выполняются из `src/java`.

## Подготовка базы

Нужны запущенная PostgreSQL и пользователь с правом создать учебную базу.
Укажите его имя в `RESCUE_DB_USER`. Имя базы должно быть свободно.

```sh
export RESCUE_DB_USER='имя_пользователя'
export RESCUE_DB_URL='jdbc:postgresql://localhost:5432/rescue_kt4'
printf 'Пароль PostgreSQL: '
stty -echo
IFS= read -r RESCUE_DB_PASSWORD
stty echo
printf '\n'
export RESCUE_DB_PASSWORD
export PGPASSWORD="$RESCUE_DB_PASSWORD"

createdb -h localhost -U "$RESCUE_DB_USER" rescue_kt4
psql -h localhost -U "$RESCUE_DB_USER" -d rescue_kt4 -v ON_ERROR_STOP=1 \
  -f ../../db/schema.sql -f ../../db/seed.sql
```

## Сборка и запуск

```sh
mvn clean package dependency:copy-dependencies
java -cp 'target/classes:target/dependency/*' rescue.app.ConsoleApp
```

Пункты меню 2 и 3 рассчитывают задымление и эталонный маршрут для выбранного
сценария. В пункте 4 программа проверяет маршрут, выставляет оценку и сохраняет
прогон с нарушениями одной транзакцией. Пункт 5 читает журнал из PostgreSQL.

## Контрольный прогон

Ввести по строкам `4`, `1`, `1`, `1 2 4 5 6 8 9`, `0`.
Ожидается эталон 98 с, время прогона 145 с, остаток воздуха 155 с, оценка 4
и сообщение о сохранении. Номер прогона выдаёт PostgreSQL.

Перезапустить программу и выбрать пункт 5. В журнале должна быть запись
для Авдеева А. А. с временем 145 с и оценкой 4. Те же значения можно проверить запросом:

```sh
psql -h localhost -U "$RESCUE_DB_USER" -d rescue_kt4 -v ON_ERROR_STOP=1 -f ../../db/queries.sql
```

На чистой базе журнал пуст до первого сохранения. Для повторной проверки
используйте новую пустую базу, указав её имя в командах и `RESCUE_DB_URL`.
После работы выполните `unset RESCUE_DB_PASSWORD PGPASSWORD`.

## Тестирование

Шаги, ожидаемые и фактические результаты приведены в [протоколе КТ4](../../tests/test_cases.md).
Проверять записи в базе можно через `db/queries.sql` командой из контрольного прогона.

После сборки регрессионный тест КТ3 можно запустить отдельно:

```sh
javac -encoding UTF-8 -cp target/classes -d target/test-classes tests/RegressionTest.java
java -cp 'target/classes:target/test-classes' RegressionTest
```
