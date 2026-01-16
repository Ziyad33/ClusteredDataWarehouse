.PHONY: build start stop restart logs test clean help

.DEFAULT_GOAL := help

build:
	docker compose build

start:
	docker compose up -d
	@sleep 5
	@echo "Application running at http://localhost:8080"
	@echo "Endpoints: /api/v1/deals/upload, /import, /import/batch, /health"

stop:
	docker compose down

restart: stop start

logs:
	docker compose logs -f

logs-app:
	docker compose logs -f app

test:
	docker run --rm -v "$$(pwd)":/app -w /app maven:3.9-eclipse-temurin-17 mvn test -B

test-coverage:
	docker run --rm -v "$$(pwd)":/app -w /app maven:3.9-eclipse-temurin-17 mvn test jacoco:report -B

clean:
	docker compose down -v --rmi local

db-shell:
	docker exec -it fxdeals-db psql -U postgres -d fxdeals

up: build start

help:
	@echo "make start|stop|restart|logs|test|clean|db-shell|up"
