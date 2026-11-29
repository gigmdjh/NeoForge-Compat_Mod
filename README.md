# NeoForge Compat Mod

모드 간 호환성을 조사해 아래 문제를 고치는 NeoForge 호환성 모드입니다.

- 렉, CPU / GPU / 메모리 사용량 개선
- 조합법, 모드 간 상호작용 문제
- 그래픽 버그, 시스템 버그

## 환경

- Java 21
- Minecraft 1.21.1
- NeoForge 21.1.x (ModDevGradle)

## 빌드

```
gradle wrapper      # 처음 한 번 (gradlew 생성)
./gradlew build
./gradlew runClient
```

## 구조

- `src/main/java/io/github/gigmdjh/compatmod/CompatMod.java`: 모드 진입점
- `src/main/resources/META-INF/neoforge.mods.toml`: 모드 메타데이터 (`gradle.properties` 값 치환)
- `gradle.properties`: 모드 ID, 버전, NeoForge 버전

## 상태

뼈대만 있는 초기 단계입니다. 실제 호환 처리는 아직 없습니다.
