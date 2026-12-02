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

Chromeware는 재배포가 금지된 라이선스("All Rights Reserved")라서 저장소에 넣지 않습니다.
컴파일 전에 `libs/` 폴더를 만들고 `chromeware-1.3.0.jar`를 넣어주세요. (git에는 올라가지 않음)

```
gradle wrapper      # 처음 한 번 (gradlew 생성)
./gradlew build
./gradlew runClient
```

## 호환 처리 목록

### MCA 색맹 특성 + Chromeware 광학 안구
- Chromeware의 광학 안구가 이식되어 있으면 MCA의 `color_blind` 특성 판정을 클라이언트에서 무효화해 색맹 화면 효과를 끔
- 광학 안구를 제거하면 MCA의 원래 색맹 판정과 화면 효과가 다시 적용됨
- MCA와 Chromeware가 모두 있을 때만 적용 (`ColorBlindnessOpticsMixin`)

### Create: Chromeware (익스텐도 그립 이식)
- 익스텐도 그립(기계팔) 이식을 왼팔에도 허용 (`ArmImplantsMixin`)
- 왼팔에 이식한 익스텐도 그립도 작동하고 도달 거리가 적용됨 (`ExtendoGripMixin`)

- 이식 화면에서 왼팔 슬롯을 눌렀을 때 익스텐도 그립이 목록에 나오게 함 (`CyberwareScreenMixin`)

### Chromeware 스캔 시야 최적화
- `ScanVision`이 프레임마다 엔티티 전부에 대해 `Netrunning.usable(player)`를 다시 계산하던 것을 같은 틱 안에서 재사용 (`NetrunningClientMixin`, spark 렌더 스레드 약 1.6%)

### Iris + Chromeware 야간 시야
- 셰이더 팩을 쓰면 Chromeware 광학 안구 야간 시야가 화면에 안 보이던 문제: Iris `nightVision` 유니폼을 Chromeware 야간 시야가 켜져 있을 때 1로 올림 (`IrisNightVisionMixin`). 셰이더 팩이 `nightVision` 유니폼을 쓰지 않으면 효과가 없음

### Legendary Survival Overhaul + Create (믹서 조합법)
`data/compatmod/recipe/`에 Create 믹서(basin) 조합법 추가. Create와 LSO가 모두 있을 때만 로드됨 (`neoforge:mod_loaded`).
- 태양 양치 씨앗: 태양 양치 잎 + 밀 씨앗 + 용암 250mB → 씨앗 2 (가열 필요)
- 금 양치 잎: 금 블록 + 태양/얼음 양치 잎 (작업대)
- 온도 저항 반지: 태양 또는 얼음 양치 잎 + 철 블록 + MCA 금반지 (`mca:gold_ring`이 있을 때만 로드)
- 얼음 양치 씨앗 (Frostworks 크라이오 주입기): 얼음 양치 잎 + 냉기 가스 250mB → 씨앗 3 (`frostworks:infusing`, Frostworks와 LSO가 있을 때만 로드)
- 물 식물 씨앗: 켈프 + 밀 씨앗 → 씨앗 2
- 따뜻한 실(가열) / 차가운 실: 실 + 해당 양치 잎
- 재료 구성은 임의 설정이므로 밸런스에 맞게 json만 고치면 됨

### Chromeware 허기 사이버웨어 + Legendary Survival Overhaul 목마름
허기에 관여하는 사이버웨어가 목마름에도 같은 방식으로 관여 (`ThirstSync`, `mixin/chromeware/thirst/*`, 서버 전용)
- 허기 소모 배율(밀도 골수, 클러치 패딩, 아이소메트릭 안정기, 유니버설 부스터, 제타테크 광폭화)을 목마름 자연 소모에도 적용
- 점프, 고릴라 펀치, 사마귀 칼날, 모노와이어, 총 발사로 드는 허기 소모를 목마름에도 부과
- 허기 회복 효과(아드레날린 부스터, 피드백 회로 등)가 수분도 같은 비율로 회복
- LSO는 리플렉션으로만 호출. 운동 프레임의 "허기 80% 이상" 조건은 허기 기준 그대로 둠

### 한국어 번역 (`assets/<모드>/lang/ko_kr.json`)
한국어가 없던 모드에 번역 추가: Chromeware, Cinematic Interactions, Cinematic Interactions: Create, Let It Walk, Create: Frostworks, Accessories. 나머지 모드는 jar가 있어야 추가할 수 있음.

### MCA Blueprint + Create (공장 건물 자동 인식)
MCA Blueprint가 건물을 스캔할 때 아래 Create 생산·가공 블록 중 **하나 이상**이 구조 안에 있으면 건물 유형을 `factory`(공장)로 판정합니다. 지도와 카탈로그 아이콘은 Create의 Mechanical Press(압착기) 아이템을 사용하며, 필요 블록 표시는 `Create 기계`로 한국어 현지화합니다.
- 가공·생산: Mechanical Press, Mechanical Mixer, Mechanical Crafter, Crushing Wheel, Millstone, Deployer, Mechanical Drill, Mechanical Saw
- 농업·기계 작업: Mechanical Harvester, Mechanical Plough, Mechanical Roller, Mechanical Arm
- 처리·물류: Encased Fan, Mechanical Pump, Spout, Basin, Depot, Packager, Repackager
- MCA가 읽는 `data/compatmod/building_types/factory.json`과 `create_factory_machines` 블록 태그로 등록하며, MCA 내부 코드를 Mixin으로 변경하지 않음
- Create가 설치되지 않은 환경에서는 해당 블록이 존재하지 않으므로 공장 판정이 발생하지 않음

### MCA Capitals 군주제 거부 취소 명령어
MCA Capitals에서 왕실 두루마리의 **Remain Ungoverned**를 선택해 군주제를 거부한 수도의 결정을 취소합니다.
- 현재 플레이어가 주민으로 등록된 MCA 마을에서 실행: `/capitalfounding unreject`
- 다른 수도를 지정: `/capitalfounding unreject <capitalId>`
- MCA Capitals가 설치된 경우에만 명령어가 등록되며, MCA의 기존 founding 명령들과 동일하게 별도 OP 제한을 두지 않음
- `monarchyRejected`를 해제하고 수도 데이터를 저장합니다. 수도는 미지정(PENDING) 상태를 유지하며, 다음 정기 검사에서 기존 왕실 두루마리가 없고 주변에 플레이어가 있으면 새 두루마리가 발급됩니다.

### MCA Capitals 군주제 거부 취소 명령어
MCA Capitals에서 왕실 두루마리의 **Remain Ungoverned**를 선택해 군주제를 거부한 수도의 결정을 취소합니다.
- 현재 플레이어가 주민으로 등록된 MCA 마을에서 실행: `/capitalfounding unreject`
- 다른 수도를 지정: `/capitalfounding unreject <capitalId>`
- OP 권한 레벨 2가 필요하며, MCA Capitals가 설치된 경우에만 명령어가 등록됨
- `monarchyRejected`를 해제하고 수도 데이터를 저장합니다. 수도는 미지정(PENDING) 상태를 유지하며, 다음 정기 검사에서 기존 왕실 두루마리가 없고 주변에 플레이어가 있으면 새 두루마리가 발급됩니다.

### 카프리 칩 (Chromeware 사이버덱, `capri/*`)
`compatmod:capri_chip` 아이템 추가(크리에이티브 도구 탭, 텍스처는 제공받은 카프리 칩 이미지).
- 사이버덱이 이식되어 있고 최대 사이버웨어 용량이 200 이상이면 우클릭 시 칩이 소모되어 장착됨
- 용량이 모자라면 카프리에게 몸을 빼앗김 (`CapriPossession`): 30초(600틱) 동안 0.5초마다 반경 16블록의 무작위 대상(몹, 다른 플레이어 포함)에게 무작위 퀵핵이 RAM·업로드 무시로 자동 발동되고 분홍 전기가 튐. 30초가 지나면 과부하로 사망. 칩은 소모되지 않음. 지속시간·간격·반경은 상수
- 카프리와 대화 (`CapriChatScreen`, `CapriTalk`): X로 사이버덱(스캐너)을 켜고 휠로 퀵핵 목록 맨 끝의 카프리 샤드를 고른 뒤 좌클릭하면 대화창이 열린다 (`CapriScannerSelectMixin`, `CapriScannerHudMixin`). MCA 상호작용 방식을 따라 대화/농담/이야기/플러팅/포옹 중 하나를 고르면 서버가 결과 후보를 가중치(baseChance+호감도 조건)로 뽑아 성공 시 호감도(하트) 상승, 실패 시 하락. 같은 행동을 반복하면 피로가 쌓여 실패 확률 증가(1분에 1씩 회복). 호감도가 0 이하에서 플러팅하면 전기 충격 2(죽지 않음). 호감도는 죽어도 유지되고 호감도에 따라 첫 인사가 바뀜
- 호감도 보너스 (`CapriBonus`): 호감도 0~100에 비례해 성능이 선형으로 상승. 사거리 4배→8배(서버 검사 포함), 업로드 1/4→1/8, 인간성 자연 회복 3배→5배, 영구 인간성 손실 15%→5%, 퀵핵 인간성 소모 3배→1배, 반격 피해 6→12, 반격 쿨타임 3초→1.5초. 호감도 0 이하는 기본 칩 성능
- 장착 효과: 인간성 15% 영구 손실(빼면 복구), 퀵핵 인간성 소모 3배, 인간성 자연 회복 3배, 사이버덱 RAM 무제한, 업로드 시간 1/4, 사거리 4배(32 -> 128칸)
- 방어 (`CapriDefense`): 플레이어를 향해 날아오는 투사체는 2블록 앞에서 분홍 전기 이펙트와 함께 멈추고 떨어짐(화염구처럼 스스로 가속하는 투사체는 그 자리에서 사라짐). 근접 공격을 받으면 그 공격을 무시하고 공격자에게 분홍 전기와 함께 방어 무시 고정 피해 6, 발동 후 3초 쿨타임
- 조합법: Create 기계식 조합기(3x5)로 제작. 철판 / 윤나는 장미석영 / 전자관 / 정밀 기계 / 강판(Sturdy Sheet) / 에메랄드, 배치 `111,161,232,545,555`
- 칩을 꽂은 본인 화면에만 카프리 픽셀 이미지가 주변을 맴돔 (`CapriClient`). 카프리 UI(대화창, 사이버덱 칩 줄, 스캐너 칩 줄)는 Chromeware의 PonderUi로 그려 크롬웨어 화면과 같은 스타일. RAM 무제한은 서버에서만 큰 값이고 클라이언트 화면에는 표시용 24칸만 줌 (큰 값을 그대로 그리면 화면이 멈춤)
- 사이버덱 탭: 인벤토리에 칩이 있으면 오른쪽 샤드 목록 맨 끝 항목으로 나오고(휠 스크롤로 선택) 좌클릭하면 장착, 장착 중이면 왼쪽 프로그램 목록 맨 끝에 나오고 좌클릭하면 뺌 (`CapriDeckPageMixin`). 칩은 사이버덱 프로그램 슬롯 하나를 차지함(슬롯이 가득 차 있으면 못 꽂고, 꽂은 동안은 프로그램을 슬롯-1개까지만 설치).
- 사이버덱을 켜는 동안(스캔 모드) 칩을 꽂은 플레이어 주변에 분홍 전기 이펙트 (`CapriDeckFx`, 본인 화면에만 보임)
- 칩을 꽂은 플레이어가 쓴 퀵핵 번개 이펙트는 분홍색 (`CapriHackFxMixin`). 방어(투사체 정지, 반격), 장악 중 퀵핵 발사, 장착/충격 때의 번개는 Chromeware 전기 이펙트(쇼트 서킷 번개)를 서버에서 그대로 보내고(`CapriEffects.bolt`) 같은 믹스인이 분홍으로 바꿈

### Chromeware + Let It Walk (키 겹침)
- Let It Walk로 조종하는 동안 Chromeware의 R(팔 하드웨어)과 B(사이버웨어 메뉴) 입력을 무시 (`PilotKeyGuard`)
- 운영체제(X)는 조종 중에도 사용 가능. Let It Walk 상승의 기본 키도 X라서, 상승 키를 B로 옮겨 쓰는 것을 전제로 함 (B는 위 보호로 조종 중 메뉴가 안 열림)
- 두 모드를 리플렉션으로만 참조하므로 어느 한쪽이 없거나 버전이 달라도 안전하게 건너뜀
- 컨트롤 화면에서는 같은 키라서 빨간색 겹침 표시가 계속 보이지만, 조종 중 실제 동작은 겹치지 않음

### 기본 키 배치 (게임 인스턴스에서 항목별 최초 1회 자동 적용)
키 설정은 Minecraft의 `options.txt`에 저장됩니다. 아래 키는 모드 원래 기본값 그대로일 때만 자동 변경하며, 사용자가 직접 지정한 키는 덮어쓰지 않습니다.
처리한 항목 ID는 `config/compatmod-key-migrations.txt`에 저장됩니다. 이 기록은 **모드 버전과 무관하게 유지**되므로, Compat Mod를 업데이트해도 이미 적용한 키를 다시 바꾸지 않습니다. 이 파일을 모드 업데이트 때 삭제하거나 초기화하지 마세요. (`KeyDefaults`)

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
- MCA 색맹 특성이 있는 플레이어로 광학 안구 이식/제거 시 화면 효과가 즉시 전환되는지

## 구조

- `src/main/java/io/github/gigmdjh/compatmod/CompatMod.java`: 모드 진입점
- `src/main/resources/META-INF/neoforge.mods.toml`: 모드 메타데이터 (`gradle.properties` 값 치환)

## 상태

호환 처리의 일부는 게임 내 검증이 필요합니다. 대상 모드 버전이 바뀌면 다시 확인해야 합니다.
