#!/bin/bash
set -e
cd "$(dirname "$0")"
rm -f -- src/main/java/org/yasmani/io/creditsimulator/access/application/GenerarAccessTokenUseCase.java
rm -f -- src/main/java/org/yasmani/io/creditsimulator/access/domain/AccessToken.java
rm -f -- src/main/java/org/yasmani/io/creditsimulator/access/infrastructure/security/SecurityConfig.java
rm -f -- src/test/java/org/yasmani/io/creditsimulator/access/application/GenerarAccessTokenUseCaseTest.java
rm -f -- src/test/java/org/yasmani/io/creditsimulator/credit/access/application/GenerarAccessTokenUseCaseTest.java
