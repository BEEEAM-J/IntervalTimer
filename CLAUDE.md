# Runpot

세트 수와 운동/휴식 시간을 설정해 인터벌 운동을 진행하는 Android 타이머 앱 (러닝 측정, 인터벌·러닝 기록 저장, 기록 히스토리 포함)

## 기술 스택
- 언어: Kotlin
- UI: Jetpack Compose + Material 3
- 아키텍처: Circuit (Screen / Presenter / Ui, 단방향 데이터 흐름) + 멀티 모듈 클린 아키텍처
- 비동기: Kotlin Coroutines / Flow
- 의존성 주입: Metro (Circuit codegen과 KSP로 연동)
- 메모리 누수 감지: LeakCanary (debug 빌드 전용, Android Studio Profiler 연동 라이브러리 `com.android.tools.studio.leakcanary:leakcanary`로 추가)
- 지도·위치: Google Maps SDK + `maps-compose`, `play-services-location`(`FusedLocationProviderClient`)
- 설정 저장: DataStore(Preferences). 설정 파일 하나에 DataStore 를 하나만 두어야 해서 `Context` 확장 프로퍼티로 만듭니다.
- 로컬 DB: Room (KSP). Room Gradle Plugin이 버전별 스키마를 `data/local/schemas/`에 내보내며, 이 JSON도 커밋합니다.
- minSdk 24 / targetSdk·compileSdk 37 / Java 17 (`maps-compose`가 JVM 17 대상이라 11에서는 inline 함수를 쓸 수 없음)
- 화면 방향: 세로 전용. `MainActivity`를 `portrait`로 고정하고 가로 화면 UI는 따로 만들지 않습니다. 단, Android 16부터 큰 화면(태블릿·폴더블)에서는 고정이 무시되므로, 화면이 가로로 표시돼도 깨지지 않게 그립니다.

## 빌드 및 테스트 명령어
- 디버그 빌드: `./gradlew :app:assembleDebug`
- 전체 단위 테스트: `./gradlew test`
- 모듈별 단위 테스트
  - 도메인(JVM 모듈): `./gradlew :domain:model:test`
  - 기능(Android 모듈): `./gradlew :feature:testDebugUnitTest`
- 린트: `./gradlew lint`

Windows(PowerShell)에서는 `./gradlew` 대신 `.\gradlew.bat`을 사용합니다.

- 파일을 삭제하거나 함수를 다른 파일로 옮긴 직후, 또는 브랜치를 바꾼 직후 증분 빌드에서 Metro 컴파일러 플러그인이 `An operation is not implemented: Unknown file`로 실패할 수 있습니다. 코드 문제가 아니라 증분 빌드 캐시 문제로, 해당 모듈을 clean한 뒤 다시 빌드하면 됩니다. (예: `./gradlew :feature:clean :app:assembleDebug`)

### Maps API 키
- 실제 키는 git에 올라가지 않는 `local.properties`에 `MAPS_API_KEY=...`로 둡니다. Secrets Gradle Plugin이 manifest의 `com.google.android.geo.API_KEY`에 넣습니다.
- 키가 없으면 커밋된 `local.defaults.properties`의 기본값이 쓰여 빌드는 되지만, 지도는 표시되지 않습니다.

### 메모리 누수 확인
- Android Studio Profiler에서 debug 앱 프로세스를 선택하고 **Find Memory Leaks with LeakCanary** task를 실행합니다.
  - 시작 시점은 **Now**(실행 중인 프로세스에 연결)를 사용합니다. 연동 라이브러리가 앱에 들어 있으므로 Process start가 필요 없습니다.
  - 단일 Activity 구조라 탭 전환만으로는 종료되는 Activity가 없으므로, `MainActivity`를 다시 생성하는 동작을 반드시 포함합니다. 세로 고정이라 화면 회전으로는 다시 생성되지 않으므로, 빠른 설정에서 **다크 모드를 전환**합니다. 전환할 때마다 이전 Activity의 회수 여부를 확인할 수 있습니다.
- debug 앱은 평소에도 `leakcanary-android`가 누수를 감시하며, 누수가 있으면 기기 알림과 logcat(`LeakCanary` 태그)으로 알려줍니다.
- release 빌드에 포함되지 않았는지는 `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` 출력에 leakcanary가 없는 것으로 확인합니다.

### 저장된 기록 확인
- Android Studio의 **App Inspection → Database Inspector**에서 `running.db`(러닝), `interval.db`(인터벌)를 엽니다.
- Room은 DB를 처음 쓸 때 열기 때문에, 앱이 DB에 접근하기 전에는 `(closed)`로 표시되고 조회할 수 없습니다. 러닝은 러닝 탭을 연 뒤(끝나지 않은 기록을 확인하며 DB 를 엽니다), 인터벌은 운동을 시작한 뒤 앱 프로세스가 살아 있을 때 확인하고, **Keep database connections open**(자물쇠 아이콘)을 켜 둡니다.

## 프로젝트 구조
패키지 루트는 `com.beeeam` 입니다.

- `:app` (`com.beeeam.runpot`): `Application`, `MainActivity`, Metro 의존성 그래프
  - `MainActivity`: 루트 백스택(`rememberSaveableBackStack(MainScreen)`) + `NavigableCircuitContent`. 상세 화면 등은 이 백스택에 쌓여 탭과 바텀바를 덮고, 시스템 뒤로 가기로 닫힙니다.
  - `di/AppGraph.kt`: 플랫폼 무관 공통 그래프. `Circuit` 인스턴스를 제공 (KMP 전환 대비로 Android 타입에 의존하지 않음)
  - `di/AndroidAppGraph.kt`: 실제 `@DependencyGraph`. `Application`을 `Context`로 바인딩하고, Service 멤버 주입(`inject()`)을 제공
  - `tracking/`: 러닝 위치 기록. 동작은 `docs/running-record-logic.md` 참고
    - `RunningTrackerImpl`: `RunningTracker` 구현체(`@SingleIn(AppScope::class)`). 위치 수집, 노이즈 필터, 구간·시간 관리. 기록을 시작·일시정지·종료할 때와 기록 중 1분마다 `RunningRepository`로 자동 저장하고, 강제 종료로 남은 기록은 다시 만들어질 때 일시정지 상태로 되살림
    - `LocationTrackingService`: 기록 중 앱을 포그라운드로 유지하는 Service(`foregroundServiceType="location"`). 기록이 끝나면 스스로 종료. `START_NOT_STICKY`라 강제 종료 후 시스템이 다시 시작하지 않으며, 되살린 기록을 재개할 때 다시 뜹니다
    - `TrackingNotification`: 기록 중 알림(거리, 경과 시간)
    - `RunningSplitAnnouncer`: 기록 중 0.5km 마다 누적 거리·운동 시간·평균 페이스 음성 안내. Service 가 기록 상태를 받을 때 함께 판단합니다
  - `interval/`: 인터벌 타이머. 동작은 `docs/interval-record-logic.md` 참고
    - `IntervalTimerImpl`: `IntervalTimer` 구현체(`@SingleIn(AppScope::class)`). 준비 카운트다운, 운동·휴식 시간, 일시정지를 관리하고 기록을 `IntervalRepository`로 자동 저장
    - `IntervalTimerService`: 타이머가 도는 동안 앱을 포그라운드로 유지하는 Service(`foregroundServiceType="specialUse"`). 시간이 흐르는 동안만 WakeLock 을 잡고, 모두 마치거나 그만두면 스스로 종료
    - `IntervalNotification`: 타이머 알림(세트, 구간, 남은 시간), `IntervalAnnouncer`: 구간 전환·3초 카운트다운·완료 음성 안내
  - `voice/VoiceAnnouncer`: TextToSpeech 로 안내 문장을 읽는 싱글톤. 읽는 동안 다른 소리를 줄이고(오디오 포커스 duck), 운동이 끝나면 `release()`로 엔진을 정리합니다
    - Service 는 생성자 주입을 쓸 수 없으므로 `onCreate()` 첫 줄에서 `appGraph.inject(this)`로 `@Inject` 필드를 채웁니다.
- `:feature` (`com.beeeam.feature`): 화면 단위 Circuit Screen / Presenter / Ui
  - `main/`: 바텀바로 탭을 전환하는 메인 화면 (`MainScreen`, `MainTab`: 인터벌 타이머, 러닝 측정, 기록, 설정). 앱을 새로 켜면 러닝 탭(`MainTab.RECORD`)부터 보여 줍니다. 바텀바(`component/MainBottomBar`)는 아이콘만 있는 알약 모양이고, 선택된 탭을 주황색 원으로 표시합니다. 누르면 바가 커지고, 누른 채로 밀면 주황 원이 손가락 아래 탭을 따라가며, 손을 뗄 때 그 탭을 선택합니다(지나가는 탭마다 화면을 바꾸지 않음). 터치는 바 전체가 받고, 탭 아이콘에는 TalkBack용 semantics만 둡니다.
    - 탭 화면은 `MainUi` 안의 `CircuitContent`로 그려져 자기 navigator 가 없습니다. 탭 화면의 이동 요청은 `onNavEvent` → `Event.ChildNav`로 메인 화면에 올리고, `MainPresenter`가 루트 navigator 로 처리합니다.
  - `timer/`: 인터벌 타이머 화면 (설정 → 준비 카운트다운 → 진행 → 완료). v2 디자인(어두운 화면)이 적용되어 `AppTheme`으로 감쌉니다.
    - 설정 화면은 세트·운동·휴식 카드(`component/SettingItem`)의 -/+ 버튼(`component/StepperButton`, 누르고 있으면 반복)으로 값을 바꾸고, 값을 누르면 휠(`WheelPicker`, `DurationPicker`)이 펼쳐집니다.
    - 타이머는 화면 밖(`IntervalTimer`, app `interval/`)에서 돕니다. Presenter 는 설정값만 들고 타이머 상태를 화면 상태로 바꿔 보여 주며 조작을 전달합니다. 기록 저장과 음성 안내는 타이머와 Service 가 합니다. 동작은 `docs/interval-record-logic.md` 참고
    - 시작할 때 Ui 가 알림 권한(Android 13+)을 묻고, 팝업이 닫힌 뒤 타이머를 시작합니다.
  - `record/`: 러닝 측정 화면. 위치 권한을 확인·요청하고, 지도에 현재 위치와 달린 경로를 표시 (시작 전 → 러닝 중 ↔ 일시정지 → 완료)
    - `RecordMapContent`(권한 허용: 지도), `RecordPermissionContent`(거부·영구 거부 안내), `LocationPermissions.kt`(권한 목록과 권한 관련 유틸)
    - 권한 확인과 요청은 Activity가 필요하므로 Ui에서 처리하고, 결과만 `PermissionUpdated` 이벤트로 Presenter에 전달합니다. 기록 중 알림 권한(Android 13+)도 같은 방식으로, 기록을 시작할 때 Ui가 요청합니다.
    - Presenter는 `RunningTracker.state`를 보여 주고 시작·일시정지·재개·종료·완료 확인을 전달하기만 합니다. 기록은 화면과 상관없이 이어집니다. 지도에 표시할 현재 위치는 화면이 보이는 동안에만 따로 받습니다.
    - 카메라는 내 위치를 따라가다가 지도를 직접 움직이면 멈추고, 내 위치 버튼(`component/MyLocationButton`)을 누르면 다시 따라갑니다. 마치면 경로 전체를 보여 줍니다.
    - 시작부터 완료 확인까지 바텀바를 숨깁니다(`HideBottomBarEffect`). 권한 안내 화면에서는 다른 탭으로 나갈 수 있도록 숨기지 않습니다.
    - `component/TrackingPanel`: 지도 아래 어두운 패널. 상태별 알약 버튼(시작 전: 시작, 러닝 중: 일시정지·종료, 일시정지: 재개·종료, 완료: 확인)과 통계 카드(`TrackingStats`: 러닝 중에는 현재 페이스, 완료 후에는 평균 페이스)
    - `TrackingStats`: 거리 카드(주황 테두리와 RUNNING·PAUSED·COMPLETE 상태 배지) 아래에 페이스·시간을 `InfoCard` 두 개로 나눠 보여 줍니다. 반쪽 카드라 값 글자는 거리보다 작게 쓰고, 그래도 모자라면 `InfoValue`가 글자를 줄여 단위까지 보이게 합니다.
    - 지도 경로(`RouteOverlay`)는 시작점을 검은 점, 끝점과 현재 위치를 주황 후광 점으로 그립니다. 끝점은 완료 후에만 보이고(`showEnd`), 기록 상세 지도도 같은 모양을 씁니다.
  - `history/`: 기록 탭. 러닝과 인터벌 기록을 위쪽 알약 칩(`HistoryKind`)으로 바꿔 봅니다.
    - `HistoryScreen`: 마친 기록 목록. 러닝 `summaries()`와 인터벌 `sessions()`를 함께 구독해 저장·삭제되면 스스로 갱신되고, 당겨서 새로고침하면 보고 있는 종류만 DB 를 다시 읽습니다. 보던 종류와 종류별 정렬(`RunningSort`: 최근·거리·시간, `IntervalSort`: 최근·세트·시간, 큰 값부터)은 `rememberRetained`로 유지하고, DB 의 최신순 목록을 Presenter 에서 다시 정렬합니다.
    - 목록 맨 위에 누적 기록 카드(`component/CumulativeStatsCard`: 러닝은 횟수·총 시간·평균 페이스·총 거리, 인터벌은 횟수·누적 세트·평균 시간·총 시간)가 함께 스크롤됩니다. 기간(전체/이번 달/이번 주, 주는 월요일 시작)은 종류별로 `rememberRetained`로 유지하고, Presenter 가 이미 읽은 목록으로 `totals()`를 계산합니다.
    - 목록은 종류별로 나눕니다. `RunningHistoryContent` + `component/RunningRecordItem`(러닝 카드: 거리, 시간·페이스 배지, 누르면 상세), `IntervalHistoryContent` + `component/IntervalRecordItem`(인터벌 카드: 총 시간, 마친 세트 배지). 두 카드 모두 `component/RecordCard` 틀을 쓰고, 목록 맨 위에 `component/RecordListHeader`(제목과 정렬 버튼)가 함께 스크롤됩니다. 인터벌 기록은 카드가 전부라 상세 화면이 없습니다.
    - 삭제는 목록에서만 합니다. 카드의 휴지통 버튼, 왼쪽으로 밀어 나오는 빨간 삭제 버튼, 끝까지 쭉 밀기(`component/SwipeToDeleteBox`) 모두 `component/DeleteRecordDialog`(지울 기록 요약을 보여 주는 확인 창)를 거칩니다. 창이 떠 있는 동안 뒤 목록을 흐리게 합니다(Android 12 이상).
    - `detail/RunningRecordDetailScreen(id)`: 기록 상세. 상태바 뒤까지 채운 경로 지도(`RouteMap`: 구간별 선, 시작·끝 점, 경로 전체에 맞춘 카메라), 뒤로 가기 버튼, 경로 전체로 되돌리는 내 위치 버튼, 아래 어두운 패널(러닝 측정 화면과 같은 `StatCards`에 날짜 칩). 목록에서 루트 백스택으로 엽니다.
  - `settings/`: 설정 탭. 음성 알림 전체 스위치와 종류별 스위치(인터벌 전환 안내, 러닝 구간 안내), 앱 정보(아이콘, 이름, 버전, 개인정보 처리방침·문의 및 피드백 줄)를 보여 줍니다. 스위치를 바꾸면 `SettingsRepository`로 바로 저장하고, 저장된 값이 다시 와서 화면에 반영됩니다. 전체 스위치를 끄면 종류별 스위치는 값은 그대로 두고 흐리게 막습니다. 개인정보 처리방침과 문의 및 피드백은 아직 연결할 곳이 없어 눌러도 동작하지 않습니다.
  - `component/`: 여러 화면에서 쓰는 공통 Composable (`WheelPicker`, `DurationPicker`, `SettingItem`, `StepperButton`, 알약 모양 버튼 `PillButton`, 이름과 값을 보여주는 카드 `InfoCard`, 지도 위 경로와 현재 위치를 그리는 `RouteOverlay` 등)
  - `util/Const.kt`: 색상 상수와 피커 값·-/+ 버튼 범위. v2 디자인의 어두운 색은 `Dark*`, `AccentOrangeDim`, `AccentOrangeBorder`, `RestCyan`입니다.
  - `util/Theme.kt`: v2 디자인의 색과 글꼴(`AppTheme`). 글꼴은 `res/font/`의 페이퍼로지(OFL)를 기울여 씁니다. 아직 밝은 디자인인 화면이 있어 v2로 바꾼 화면만 감쌉니다.
  - `util/SystemBarIcons.kt`: 화면이 보이는 동안 상태바·내비게이션 바 아이콘 색을 바꾸는 효과. 요청을 쌓아 두고 가장 나중에 나타난 화면의 요청을 따르므로, 전환 중 이전 화면이 늦게 사라져도 새 화면의 색이 유지됩니다.
  - `util/FeatureUtil.kt`: 공용 표시 형식 (남은 시간 `toClockText`, 운동 시간 `toElapsedText`, 거리 `distanceText`, 페이스 `paceText`, 날짜·시각 `dateTimeText` 등)
- `:domain:model`: 순수 Kotlin 도메인 모델과 계산 로직
  - 인터벌 타이머: `IntervalConfig`(`completedSetsAt()`로 마친 세트 수 계산), `TimerProgress`, `Phase`, `IntervalSession`(인터벌 운동 기록)
  - 러닝 기록: `GeoPoint`(거리 계산), `LocationPoint`, `RunningSession`(일시정지마다 나뉘는 구간 목록), `RunningSummary`(경로 없는 목록용 요약), `RunningStats`, `RunningPace.kt`(페이스 계산), `LocationNoiseFilter`(GPS 노이즈 필터), `TrackingState`(기록 상태). 자세한 동작은 `docs/running-record-logic.md` 참고
  - 인터벌 타이머 상태: `IntervalTimerState`(`Idle`, `Preparing`, `Active`), 준비 시간 `INTERVAL_PREPARE_DURATION`, `INTERVAL_GO_DURATION`
  - 러닝 음성 안내 간격: `RunningSplits.kt`(`RUNNING_SPLIT_METERS`, `completedSplits()`)
  - 설정: `VoiceSettings`(음성 안내 전체·종류별 스위치. 실제로 안내할지는 `announcesIntervalTransitions`, `announcesRunningSplits`로 판단)
  - 누적 통계: `RecordStats.kt`(`StatsPeriod`, 기간 시작 `startOf()`, `RunningTotals`·`IntervalTotals`, `totals()`). 자세한 규칙은 `docs/running-record-logic.md`, `docs/interval-record-logic.md` 참고
- `:domain:repository`: Repository 등 다른 계층이 구현하는 인터페이스 (`LocationRepository`, `RunningTracker`, `RunningRepository`, `IntervalRepository`, `IntervalTimer`, `SettingsRepository`). `Flow`를 쓰므로 `kotlinx-coroutines-core`를 `api`로 의존합니다.
- `:domain:usecase`: UseCase (현재 비어 있음)
- `:data:local` (`com.beeeam.data.local`): 기기 안의 데이터를 다루는 구현. 책임별로 패키지를 나눕니다.
  - `location/`: `LocationRepositoryImpl` (`FusedLocationProviderClient`로 현재 위치 조회와 연속 위치 업데이트). 위치 권한도 이 모듈의 manifest에 선언합니다.
  - `db/`: Room 기록 저장. 운동 종류별로 DB를 따로 둡니다. (러닝 `RunningDatabase`(`running.db`), 인터벌 `IntervalDatabase`(`interval.db`))
    - `RunningDatabase` + `RunningDatabaseProviders`(`@BindingContainer`로 DB 싱글톤과 DAO를 그래프에 제공), `RunningSessionDao`, `RunningSessionEntity`·`LocationPointEntity`
    - `RunningRepositoryImpl`: 도메인 모델 ↔ 엔티티 변환. 목록(`summaries()`, 마친 기록만)은 경로 없이, 상세(`session(id)`)는 경로까지 읽습니다. 갱신(`update()`)할 때는 마지막으로 저장된 지점 뒤의 지점만 추가합니다. (DB 버전 2)
    - `IntervalDatabase` + `IntervalDatabaseProviders`, `IntervalSessionDao`, `IntervalSessionEntity`, `IntervalRepositoryImpl`. DB를 열 때(`onOpen`) 강제 종료로 진행 중으로 남은 기록을 마지막 저장 시각으로 마무리합니다.
    - 테이블을 바꾸면 DB `version`을 올리고 마이그레이션을 추가합니다.
  - `settings/`: `SettingsRepositoryImpl` (DataStore `settings` 파일에 설정 저장. 저장된 값이 없는 항목은 `VoiceSettings` 기본값(켜짐))
  - 패키지가 커지면 별도 모듈로 분리합니다. 구현체는 `@ContributesBinding`으로만 연결되므로 feature·domain 코드는 바뀌지 않습니다.
- `:data:remote`: 서버 통신 구현 (현재 비어 있음). GPS처럼 기기에서 얻는 데이터는 여기가 아니라 `:data:local`에 둡니다.

의존 방향: `app` → `feature`, `data:local`, `domain:repository` / `feature` → `domain:model`, `domain:repository` / `data` → `domain`. 도메인 모듈은 Android 의존성 없이 순수 JVM 모듈로 유지합니다.
- `app`이 data 모듈을 의존하는 것은 Metro 때문입니다. `@ContributesBinding` 구현체는 그래프(`AndroidAppGraph`)가 있는 app의 classpath에 있어야 그래프에 합쳐집니다.

## 참고 문서
로직의 동작과 설계 이유를 정리한 문서입니다. 해당 로직을 쓰거나 수정하는 작업을 시작하기 전에 먼저 읽습니다.

- `docs/running-record-logic.md`: 러닝 기록 로직. 구간(일시정지) 처리, 거리·페이스 계산, GPS 노이즈 필터와 기준값, 기록 상태와 `RunningTracker`, 포그라운드 Service와 복구 정책, 기록 저장(테이블 구조, 기록 중 자동 저장, 강제 종료 후 복구, DB 버전 이력)
- `docs/interval-record-logic.md`: 인터벌 기록 로직. 마친 세트 기준, 저장 시점, 테이블 구조, 강제 종료로 남은 기록 정리, 다른 탭에 있을 때의 한계

문서에 정리된 로직을 바꾸면 문서도 함께 갱신합니다. 문서 갱신은 로직을 바꾼 커밋에 함께 넣습니다.

## 코드 규칙
- Kotlin 공식 코딩 컨벤션을 따릅니다.
- 화면은 Circuit 패턴으로 작성합니다. ViewModel은 사용하지 않습니다.
  - `XxxScreen`: `@Parcelize data object` + `ParcelableScreen`. 안에 `State`(`CircuitUiState`, 마지막 파라미터로 `eventSink: (Event) -> Unit`)와 `sealed interface Event`(`CircuitUiEvent`)를 정의합니다.
  - `XxxPresenter`: `@CircuitInject(XxxScreen::class, AppScope::class)` + `@Inject`. `@Composable present()`에서 상태를 만들고 이벤트를 처리합니다.
  - `XxxUi`: `@CircuitInject(XxxScreen::class, AppScope::class)`가 붙은 `@Composable` 함수. `State`만 그리고, 사용자 입력은 `eventSink`로 전달합니다.
- Presenter/Ui는 `@CircuitInject`로 자동 등록되므로 `Circuit`에 수동 등록하지 않습니다.
- Presenter 가 `Navigator`나 화면 인자(`XxxScreen(id)` 등)를 받아야 하면 Metro assisted injection 을 씁니다. 클래스에 `@AssistedInject`, 해당 파라미터에 `@Assisted`를 붙이고, `@CircuitInject`는 클래스 대신 안에 둔 `@AssistedFactory fun interface Factory`에 붙입니다. (예: `MainPresenter`, `RunningRecordDetailPresenter`)
- 탭 이동·설정 변경 후에도 유지돼야 하는 Presenter 상태는 `rememberRetained`를 사용합니다.
- 시간은 `kotlin.time.Duration` / `TimeSource`로 다루고, 테스트를 위해 `TimeSource`는 생성자로 주입받습니다.
- 순수 계산 로직은 `:domain:model`에 두고, Presenter에는 상태 관리만 둡니다.
- feature가 app·data 계층의 기능(Repository, Service 같은 Android 컴포넌트 등)을 써야 할 때는 **인터페이스로 의존성을 역전**합니다.
  - 인터페이스는 `:domain:repository`에 두고, feature는 인터페이스만 의존합니다.
  - 구현체는 구현에 필요한 것을 아는 모듈(data 또는 app)에 두고 `@ContributesBinding(AppScope::class)`로 그래프에 연결합니다. 실행할 때 Metro가 구현체를 넣어 줍니다.
  - 예: `LocationRepository`(domain) ← `LocationRepositoryImpl`(data), `RunningTracker`(domain) ← `RunningTrackerImpl`(app, 위치 추적 Service 제어), `IntervalTimer`(domain) ← `IntervalTimerImpl`(app, 타이머 Service 제어)
  - feature가 app을 직접 의존하면 `app → feature → app` 순환 의존이 되므로 만들지 않습니다.
- domain 인터페이스의 구현체는 `XxxImpl`로 이름을 짓습니다. (예: `LocationRepository` → `LocationRepositoryImpl`) 구현체도 인터페이스와 같은 이름으로 부르면 헷갈리기 때문입니다.
- 문자열은 하드코딩하지 않고 각 모듈의 `res/values/strings.xml`에 둡니다.
- 색상 등 공통 상수는 `feature/util/Const.kt`에 `internal`로 둡니다.
- KDoc과 주석은 기존 코드처럼 한국어로, 의도(왜)를 중심으로 작성합니다.
- 테스트 코드는 사용자가 직접 작성합니다. 기능을 구현할 때 테스트 코드를 작성하지 않습니다. (도메인 로직은 JUnit, Presenter는 `circuit-test`를 사용)
  - 기존 테스트(`IntervalConfigTest`, `GeoPointTest`)는 참고용으로 남겨 둡니다.
- 기존 코드 스타일과 네이밍을 우선 따릅니다.

## 작업 방식
- 코드를 수정하기 전에 관련 파일을 먼저 읽고, 변경 계획을 짧게 설명합니다.
- 한 번에 큰 변경을 하지 않고, 작은 단위로 나눠서 수정합니다.
- 변경 후에는 빌드가 통과하는지 확인합니다.
- 요청하지 않은 파일은 수정하지 않습니다. 단, 아래 CLAUDE.md 갱신은 예외입니다.
- 모듈·패키지 구조, 기술 스택, 코드 규칙에 영향을 주는 변경을 하면 CLAUDE.md의 관련 항목도 같은 작업 안에서 함께 수정합니다.
  - 특히 `구현 예정`, `추가 예정`, `현재 비어 있음`으로 표시된 항목을 구현하면 해당 표시를 지우고 실제 구조와 역할로 바꿉니다.
  - CLAUDE.md 변경은 코드 변경과 별도의 커밋으로 분리합니다.

## 하지 말아야 할 것
- `build/`, `.gradle/` 폴더와 `local.properties`는 수정하지 않습니다.
- API 키나 비밀번호를 코드에 직접 넣지 않습니다.
- 라이브러리 버전은 `gradle/libs.versions.toml`에서만 관리하고, 임의로 올리지 않습니다.
- 사용자가 요청하기 전에는 `git push`를 하지 않습니다.

## 커밋 및 PR 규칙

### 작성 원칙
- 커밋 메시지와 PR은 **영어**로 작성합니다.
- 작성하기 전에 `git log`와 이전 PR을 확인하고, **같은 형태와 톤**으로 작성합니다.
- 커밋은 **하나의 목적 단위로 묶어서** 진행합니다. 하나의 커밋에는 하나의 목적만 담되, 파일마다 따로 쪼개지 않습니다.
  - 같은 목적의 설정·의존성 변경은 한 커밋으로 묶습니다. (예: 플러그인 적용 + `libs.versions.toml` 항목 + manifest 설정 → "지도 API 사용을 위한 의존성 설정")
  - 함께 쓰이는 변경은 한 커밋으로 묶습니다. (예: 도메인 모델 + 그 모델을 쓰는 Repository 인터페이스, Repository 구현체 + 그것을 그래프에 연결하는 모듈 의존성)
- 커밋하기 전에 `git status`와 `git diff`로 변경 내용을 확인하고, 관련 없는 파일은 포함하지 않습니다.

### 형식
커밋과 PR 모두 아래 형식을 따릅니다.

```
Title

Detailed description of the changes

Test
- Gradle build [ ]
- APK runs normally [ ]
- Tested the changed behavior on a device [ ]

Related issues
```

### 작성 방법
- 제목은 한 줄로 간결하게 쓰고, 무엇을 했는지가 드러나게 합니다.
- 상세 작업 내용에는 **무엇을, 왜** 변경했는지 씁니다.
- 테스트 항목은 **실제로 확인한 항목만** `[x]`로 체크하고, 확인하지 못한 항목은 `[ ]`로 남깁니다. 확인하지 않은 항목을 체크하지 않습니다.
- 관련 이슈가 없으면 `None`으로 적습니다.
- 커밋 메시지와 PR에 `Co-Authored-By: Claude ...` 같은 공동 작성자 표시를 붙이지 않습니다. 위 형식의 `Related issues` 항목으로 끝냅니다.


## 응답 언어
- 설명과 대화는 한국어로 답합니다.
- 코드 주석은 한국어로 작성합니다.
- 커밋 메시지와 PR은 영어로 작성합니다.