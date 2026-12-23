# ЛР 4. Обмен событиями через Kafka

Запустите `docker compose up -d --wait`, затем сервер. Один брокер Apache Kafka в режиме KRaft слушает localhost:9092. Приложение создаёт топик jobs.applications.v1 с одной партицией. Это локальная конфигурация без резервирования.

## Как проходит событие

1. POST /api/applications добавляет отклик и ApplicationSubmitted в таблицу event_outbox внутри одной транзакции. При первом PATCH /api/applications/{id}/review создаётся ApplicationReviewed. Повторный PATCH сохраняет прежний результат.
2. HTTP-клиент получает ответ после записи в PostgreSQL. Отправки в Kafka он не ждёт. Фоновая задача каждые 500 мс выбирает до 20 сообщений. Ключ — идентификатор отклика. В сообщении есть UUID, тип, время и идентификаторы отклика, вакансии и кандидата. Письмо и email в Kafka не передаются.
3. После подтверждения брокера отправитель удаляет запись из очереди. Если транзакция сорвалась, следующая попытка может повторить отправку с тем же UUID.
4. Потребитель каталога в группе jobs-catalog-v1 записывает событие в catalog_events. Ограничения уникальности и ON CONFLICT DO NOTHING не дают учесть дубликат дважды. Подтверждение смещения следует за успешной обработкой. Статистика может отставать от REST на время доставки.

## Демонстрация

Выполните demo.ps1. Подставьте ID созданной вакансии. После доставки двух событий ожидаются submitted=1 и reviewed=1.

~~~powershell
$id = Read-Host "ID вакансии"
Invoke-RestMethod "http://localhost:8080/api/vacancies/$id/stats"
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic jobs.applications.v1 --from-beginning --timeout-ms 5000
~~~

Для проверки сбоя при работающем приложении остановите только брокер командой `docker compose stop kafka`. Повторите demo.ps1. Временные ошибки публикации ожидаемы. Проверьте очередь и снова включите брокер.

~~~powershell
docker compose exec postgres psql -U jobs -d jobs -c "select seq, application_id from event_outbox"
docker compose start kafka
~~~

Дождитесь восстановления соединения. Очередь должна опустеть, а статистика новой вакансии обновиться. В KafkaDeliveryTest одно событие отправляется дважды. OutboxTest проверяет откат и доставку двух разных событий через настоящий брокер.
