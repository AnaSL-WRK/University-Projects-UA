# Continuous Integration Pipeline

## 1. Introdução
Esta pipeline de CI garante compilação, testes, cobertura e análise estática a cada push/PR para `main` e `dev`, conforme as práticas exigidas nas guidelines TQS.

## 2. Visão Geral
- **Triggers**: push e pull_request para `main` e `dev`
- **Jobs**:
  1) `build` — Compilação, testes unitários/integration, JaCoCo, artefactos
  2) `sonar` — Análise estática (SonarCloud) e decoração de PR

## 3. YAML da Pipeline (atual)

```yaml
name: Backend CI

on:
  push:
    branches: [ "main", "dev" ]
  pull_request:
    branches: [ "main", "dev" ]

permissions:
  contents: read
  pull-requests: write
  checks: write

concurrency:
  group: backend-ci-${{ github.ref }}
  cancel-in-progress: true

jobs:
  build:
    name: Build & Test (Java 21)
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven

      - name: Build, test and generate JaCoCo
        working-directory: ./backend
        run: mvn -B clean verify

      - name: Publish JUnit report to Summary
        if: always()
        uses: dorny/test-reporter@v1
        with:
          name: Unit Tests
          path: backend/target/surefire-reports/*.xml
          reporter: java-junit

      - name: Archive unit test reports
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: junit-reports
          path: backend/target/surefire-reports

      - name: Archive JaCoCo coverage report (html + xml)
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: jacoco-report
          path: |
            backend/target/site/jacoco
            backend/target/site/jacoco/jacoco.xml

      - name: Archive compiled classes
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: java-binaries
          path: backend/target/classes

  sonar:
    name: SonarCloud Analysis
    runs-on: ubuntu-latest
    needs: build
    steps:
      - name: Checkout
        uses: actions/checkout@v4
        with:
          fetch-depth: 0

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven

      - name: Download JaCoCo coverage report
        uses: actions/download-artifact@v4
        with:
          name: jacoco-report
          path: backend/target/site/jacoco

      - name: Download compiled classes
        uses: actions/download-artifact@v4
        with:
          name: java-binaries
          path: backend/target/classes

      - name: SonarCloud Scan (push & PR)
        uses: SonarSource/sonarcloud-github-action@v2
        with:
          projectBaseDir: ./backend
          args: >
            -Dsonar.organization=${{ vars.SONAR_ORG }}
            -Dsonar.projectKey=${{ vars.SONAR_PROJECT_KEY }}
            -Dsonar.java.binaries=backend/target/classes
            -Dsonar.coverage.jacoco.xmlReportPaths=backend/target/site/jacoco/jacoco.xml
        env:
          SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
