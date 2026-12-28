# 인터벌 기록 로직

인터벌 운동 기록을 저장하는 로직을 정리한 문서입니다. 이슈 #27 에서 추가했습니다.

로직을 수정하면 이 문서도 함께 갱신합니다.

## 모델

### `IntervalSession` (`:domain:model`)

```kotlin
data class IntervalSession(
    val id: Long,                 // DB 가 정함. 저장 전에는 0
    val startedAt: Instant,       // 준비 카운트다운이 끝나 운동을 시작한 시각
    val endedAt: Instant?,        // 진행 중이면 null
    val config: IntervalConfig,   // 세트 수, 운동·휴식 시간
    val completedSets: Int,       // 마친 세트 수
    val duration: Duration,       // 운동한 시간 (일시정지 제외)
)
```

- `isCompleted`: 모든 세트를 마쳤는지(`completedSets == config.sets`). `false`이고 `endedAt`이 있으면 중간에 그만둔 기록입니다.

### 마친 세트 수: `IntervalConfig.completedSetsAt(elapsed)`

**세트의 운동 구간이 끝나면 그 세트를 마친 것으로 봅니다.** 휴식은 따지지 않습니다.

| 시점 | 마친 세트 수 |
|---|---|
| n 세트 운동 중 | n - 1 |
| n 세트 휴식 중 | n |
| 모든 세트 완료 | 전체 세트 수 |

- 마지막 세트 뒤에는 휴식이 없습니다.
- 운동을 끝내고 쉬는 중에 그만둬도 그 세트는 한 것으로 보는 것이 자연스럽기 때문입니다.
- 휴식 시간이 0 이면 운동 구간이 끝나는 순간 다음 세트 운동이 시작되므로, 그때 마친 세트 수가 늘어납니다.

### 누적 통계: `List<IntervalSession>.totals(since)` (#38)

기록 탭 위쪽 누적 기록 카드의 값입니다. 기간(전체 / 이번 달 / 이번 주, 주는 월요일 시작)을 정하는 규칙은 러닝과 같습니다. (`docs/running-record-logic.md`의 누적 통계 참고)

- `IntervalTotals`: 횟수, 누적 세트(`completedSets`의 합. 중간에 그만둔 기록도 마친 세트까지는 셈), 총 운동 시간
- 평균 시간: 총 운동 시간 ÷ 횟수. 기록이 없으면 0 입니다.

## 타이머 (`IntervalTimer`, #51)

타이머는 화면 밖에서 돕니다. 다른 탭에 있거나 화면이 꺼져도 시간이 흐르고, 세트를 마칠 때 바로 저장되며, 음성 안내가 나옵니다.

| 구성 요소 | 위치 | 역할 |
|---|---|---|
| `IntervalTimerState` | `:domain:model` | `Idle`(설정 중), `Preparing`(준비 카운트다운, 준비 시간 `INTERVAL_PREPARE_DURATION` 10초 + "Go!" `INTERVAL_GO_DURATION` 1초), `Active`(운동 중 또는 모두 마침 `isFinished`, 일시정지 `isPaused`) |
| `IntervalTimer` | `:domain:repository` | `state: StateFlow`, `start(config)`, `skipPreparation()`, `pause()`, `resume()`, `stop()` |
| `IntervalTimerImpl` | app `interval/` | 앱 전체에서 하나(`@SingleIn`). 0.1초마다 `TimeMark` 기준으로 경과 시간을 갱신하고, 기록을 저장합니다. 모든 상태 변경은 한 스레드에서 순서대로 처리합니다. |
| `IntervalTimerService` | app `interval/` | 준비를 시작하면 뜨는 포그라운드 Service. 알림(`IntervalNotification`)과 음성 안내(`IntervalAnnouncer`)를 맡고, 시간이 흐르는 동안만 WakeLock 을 잡습니다. 모두 마치거나 그만두면 스스로 종료합니다. |
| `IntervalTimerPresenter` | feature `timer/` | 설정값(세트·운동·휴식)만 들고, 타이머 상태를 화면 상태로 바꿔 보여 주며 조작을 전달합니다. |

- **포그라운드 Service 종류는 `specialUse`입니다.** 위치·미디어 재생 등 정해진 종류에 맞지 않기 때문입니다. Play 스토어에 올릴 때는 사용 목적 설명이 필요합니다(manifest 의 `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`).
- **WakeLock**: 화면이 꺼지면 기기가 잠들어 타이머가 멈출 수 있으므로, 준비·운동·휴식 중에는 CPU 를 깨워 둡니다(`PARTIAL_WAKE_LOCK`, 최대 3시간). 일시정지 중에는 놓습니다.
- 타이머는 프로세스 안에만 있어서, 앱이 강제 종료되면 이어 갈 수 없습니다. Service 는 `START_NOT_STICKY`이고, 남은 기록은 아래 "강제 종료로 남은 기록 정리"대로 마무리됩니다.
- 알림: "2/5세트 · 운동"과 구간의 남은 시간(크로노미터가 거꾸로 셈). 구간이나 일시정지 여부가 바뀔 때만 다시 그립니다. 시작할 때 화면이 알림 권한(Android 13+)을 묻고, 거부해도 타이머는 돕니다.

### 음성 안내 (`IntervalAnnouncer`)

설정 탭의 음성 알림과 인터벌 전환 안내가 모두 켜져 있을 때만 읽습니다(`VoiceSettings.announcesIntervalTransitions`).

| 시점 | 안내 |
|---|---|
| 운동 시작 | "2세트 운동 시작. 3세트 남음." 마지막 세트는 "마지막 세트 운동 시작." |
| 휴식 시작 | "2세트 완료. 휴식." |
| 준비·운동·휴식이 끝나기 3초 전부터 | "셋", "둘", "하나" (5초보다 짧은 구간은 세지 않음) |
| 모두 마침 | "운동 완료. 5세트를 모두 마쳤어요." |

- 구간(준비, 운동 n세트, 휴식 n세트, 완료)이나 카운트다운 숫자가 바뀔 때만 읽습니다.
- 일시정지 중이거나 안내를 꺼 둔 동안에도 지금 구간을 기억해 두어, 재개하거나 다시 켰을 때 지난 안내를 읽지 않습니다.
- 읽기는 러닝과 같은 `VoiceAnnouncer`가 합니다. 모두 마쳐 Service 가 끝나도 완료 안내는 끝까지 읽은 뒤 엔진을 정리합니다.

## 저장 시점 (`IntervalTimerImpl`)

기록은 타이머(`IntervalTimerImpl`)가 저장합니다. 사용자가 저장 버튼을 누르지 않아도 자동으로 저장합니다.

| 시점 | 저장 |
|---|---|
| 준비 카운트다운이 끝나 운동을 시작할 때 (건너뛰기 포함) | 진행 중인 기록 생성 (`endedAt` 없음, 마친 세트 0) |
| 마친 세트 수가 늘었을 때 | 진행 상황 갱신 (**세트마다 저장**) |
| 일시정지할 때 | 진행 상황 갱신 |
| 모든 세트를 마쳤을 때 | 종료 (`endedAt` 기록, 완료) |
| 중간에 "종료"를 눌렀을 때 | 종료 (`endedAt` 기록, 마친 세트까지) |

- 준비 카운트다운 중에 그만두면 운동을 시작하지 않았으므로 기록을 만들지 않습니다.
- 종료까지 저장한 기록은 다시 바꾸지 않습니다. 완료 화면의 "종료" 버튼도 같은 `Stop` 이벤트이지만, 이미 저장한 완료 기록을 덮어쓰지 않습니다.
- 시작·종료 시각은 `Clock`(실제 시각), 운동 시간은 타이머의 경과 시간(`TimeSource`)입니다. 둘 다 테스트를 위해 생성자로 주입받습니다.
- **저장은 호출한 순서대로 하나씩 처리합니다(`Mutex`).** 시작 직후 바로 일시정지해도 기록을 만든 뒤에 갱신합니다.
- 타이머가 화면 밖에서 돌기 때문에 탭을 옮기거나 화면이 꺼져도 세트를 마치는 즉시 저장되고, 모두 마친 시각이 그대로 종료 시각으로 남습니다. (#51 전에는 타이머가 Presenter 안에 있어 다른 탭에 있는 동안 끝난 세트는 돌아올 때 저장됐습니다.)
- 저장에 실패해도 타이머는 계속하고, 오류만 로그로 남깁니다.
- 운동 시간은 전체 시간을 넘지 않게 저장합니다. 타이머가 0.1초마다 경과 시간을 갱신해서, 끝난 직후에는 조금 넘을 수 있기 때문입니다.

## 저장 (`IntervalRepository`)

| 구성 요소 | 위치 | 역할 |
|---|---|---|
| `IntervalRepository` | `:domain:repository` | `create(session)`(id 반환), `update(session)`, `sessions(): Flow`(마친 기록, 최신순), `delete(id)` |
| `IntervalRepositoryImpl` | `:data:local` | 도메인 모델 ↔ 엔티티 변환. 저장할 때마다 `updated_at`을 지금 시각으로 남김 |
| `IntervalDatabase`, `IntervalSessionDao` | `:data:local` | Room DB(`interval.db`)와 DAO. DB 는 `@SingleIn(AppScope::class)`로 하나만 만듭니다. |

러닝 기록(`RunningDatabase`)과 DB 를 따로 둡니다. 운동 종류마다 필요한 값과 버전 관리가 서로 영향을 주지 않게 하기 위해서입니다.

### 테이블

| 테이블 | 열 |
|---|---|
| `interval_session` | `id`(자동), `started_at`, `ended_at`(진행 중이면 비어 있음), `updated_at`(마지막 저장 시각), `sets`, `work_millis`, `rest_millis`, `completed_sets`, `duration_millis` |

- 시각은 1970년 기준 밀리초, 시간은 밀리초로 저장합니다.
- 설정값(`IntervalConfig`)은 열로 펼쳐서 저장합니다.
- 경로처럼 무거운 데이터가 없으므로, 러닝 기록과 달리 목록용과 상세용 조회를 나누지 않습니다.
- `sessions()`는 마친 기록(`ended_at`이 있음)만 돌려줍니다.
- **테이블을 바꾸면** `IntervalDatabase`의 `version`을 올리고 마이그레이션을 추가합니다. 버전별 구조는 `data/local/schemas/`에 JSON 으로 남기고 커밋합니다.

### 강제 종료로 남은 기록 정리

앱이 운동 중에 강제 종료되면 종료를 저장할 기회가 없어서 `ended_at`이 빈 채로 남습니다.

```
19:00:00  운동 시작        → 생성 (ended_at 없음, completed_sets 0)
19:01:00  1세트 완료       → 갱신 (completed_sets 1, updated_at 19:01:00)
19:02:00  2세트 완료       → 갱신 (completed_sets 2, updated_at 19:02:00)
19:02:30  앱 강제 종료
다음 실행 → DB 를 열 때 ended_at = 19:02:00 으로 마무리 → "2세트까지 하고 중단"
```

- **DB 를 열 때(Room `onOpen` 콜백)** `ended_at`이 비어 있는 기록을 `ended_at = updated_at`으로 마무리합니다.
- DB 는 앱 프로세스마다 한 번 열리고, 새 프로세스가 시작된 시점에는 진행 중인 운동이 있을 수 없습니다. 그래서 이때 남아 있는 진행 중 기록은 모두 이전 실행에서 끝나지 못한 것입니다.
- 모든 조회·저장은 DB 를 연 뒤에 실행되므로, 새 기록을 만들거나 목록을 읽기 **전에 항상 먼저 정리됩니다.**
- 인터벌 타이머는 이어서 할 수 없으므로 러닝 기록(#28)과 달리 복구하지 않고 "중단"으로만 남깁니다.
