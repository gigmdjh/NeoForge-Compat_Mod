# NeoForge Compat Mod

모드 간 호환성 문제와 성능 병목을 조사해 수정하는 NeoForge 호환성 모드입니다.

- 렉, CPU / GPU / 메모리 사용량 개선
- 조합법, 모드 간 상호작용 문제
- 그래픽 버그, 시스템 버그

## 환경

- Java 21
- Minecraft 1.21.1
- NeoForge 21.1.x (ModDevGradle)

## 빌드

Chromeware는 재배포가 금지된 라이선스("All Rights Reserved")라서 저장소에 넣지 않습니다.
컴파일 전에 `libs/` 폴더를 만들고 `chromeware-1.3.0.jar`를 넣어주세요. (git에는 올라가지 않음)

```
gradle wrapper      # 처음 한 번 (gradlew 생성)
./gradlew build
./gradlew runClient
```

## 클라이언트 성능 옵션

### Iris 그림자 렌더링

프로파일에서 Iris의 `ShadowRenderer.renderShadows`가 렌더 스레드의 유의미한 비용으로 확인되어, Iris가 설치된 경우에만 그림자 렌더링 패스를 생략할 수 있는 옵션을 추가했습니다.

- 설정 파일: `config/compatmod-client.toml`
- 옵션: `performance.disableIrisShadowRendering`
- 기본값: `true`
- `true`: Iris 그림자 렌더링 패스를 생략해 렌더링 부하를 줄입니다. 셰이더 그림자는 표시되지 않습니다.
- `false`: Iris 그림자 렌더링을 원래대로 사용합니다.

설정을 바꾼 뒤 게임을 완전히 재시작해 비교하세요. 셰이더 팩에 따라 그림자 외의 시각적 결과가 달라질 수 있으므로, 문제가 보이면 이 값을 `false`로 변경하면 됩니다. Iris가 설치되지 않은 경우에는 해당 믹스인이 적용되지 않습니다.

이 옵션은 그림자를 계산하지 않는 방식이라 성능 향상을 보장하지 않으며, 그림자 효과를 희생하는 대신 렌더링 작업을 줄이는 선택지입니다. 테스트할 때는 같은 월드·장소·시야 방향에서 FPS와 끊김을 비교하는 것이 좋습니다.

## 호환 처리 목록

### Create: Chromeware (익스텐도 그립 이식)

- 익스텐도 그립(기계팔) 이식을 왼팔에도 허용 (`ArmImplantsMixin`)
- 왼팔에 이식한 익스텐도 그립도 작동하고 도달 거리가 적용됨 (`ExtendoGripMixin`)
- 이식 화면에서 왼팔 슬롯을 눌렀을 때 익스텐도 그립이 목록에 나오게 함 (`CyberwareScreenMixin`)

### Chromeware + Let It Walk (키 겹침)

- Let It Walk로 조종하는 동안 Chromeware의 R(팔 하드웨어)과 B(사이버웨어 메뉴) 입력을 무시 (`PilotKeyGuard`)
- 운영체제(X)는 조종 중에도 사용 가능. Let It Walk 상승의 기본 키도 X라서, 상승 키를 B로 옮겨 쓰는 것을 전제로 함 (B는 위 보호로 조종 중 메뉴가 안 열림)
- 두 모드를 리플렉션으로만 참조하므로 어느 한쪽이 없거나 버전이 달라도 안전하게 건너뜀
- 컨트롤 화면에서는 같은 키라서 빨간색 겹침 표시가 계속 보이지만, 조종 중 실제 동작은 겹치지 않음

### 기본 키 배치 (플레이어마다 최초 1회 자동 적용)

키 설정은 각 플레이어의 `options.txt`에 저장되므로, 모드가 처음 실행될 때 아래 키가 **모드 원래 기본값 그대로일 때만** 바꿉니다.
직접 바꿔둔 키는 건드리지 않고, 처리한 항목은 `config/compatmod-key-migrations.txt`에 기록해서 다시 되돌리지 않습니다.
(다시 적용하려면 그 파일을 지우세요. 대상 모드가 없으면 기록하지 않고 나중에 다시 확인합니다.) (`KeyDefaults`)

| 기능 | 원래 기본값 | 적용 값 |
|---|---|---|
| Chromeware 능력 휠 | V | C |
| Let It Walk 상승 | X | B |
| Legendary Survival Overhaul 신체 상태 | H | Home |

### Cinematic Interactions: Create

- 이식된 익스텐도 그립을 손에 든 것과 같게 취급: 3x3 초과 기계식 조합기 벽, 먼 거리 조작 (`GripMixin`)
- 핸드 크랭크 조작 시 허기 소모 면제 (`CrankMenuMixin`)

각 믹스인은 대상 모드가 설치된 경우에만 적용됩니다 (`CompatMixinPlugin`).

## 확인 필요 (게임에서 테스트 전)

- 왼팔 이식 후 1인칭 팔 렌더링, 이식 화면(CyberwareScreen)의 슬롯 표시
- 양팔 이식 시 도달 거리가 겹쳐서 적용되는지
- Iris 그림자 최적화 옵션을 켠 상태에서 셰이더 팩의 화면이 정상적으로 표시되는지와 실제 FPS 차이

## 구조

- `src/main/java/io/github/gigmdjh/compatmod/CompatMod.java`: 모드 진입점 및 클라이언트 설정 등록
- `src/main/resources/META-INF/neoforge.mods.toml`: 모드 메타데이터 (`gradle.properties` 값 치환)
- `src/main/resources/compatmod.mixins.json`: Mixin 등록
- `src/main/java/io/github/gigmdjh/compatmod/config/CompatClientConfig.java`: 클라이언트 성능 옵션

## 상태

Chromeware 및 Cinematic Interactions의 호환 기능이 구현되어 있으며, Iris 그림자 렌더링을 선택적으로 생략하는 성능 옵션이 추가되었습니다. 런타임 호환성과 실제 성능 효과는 게임에서 테스트해야 합니다.
