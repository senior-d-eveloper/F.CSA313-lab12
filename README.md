# Лаб 12 — Загварт суурилсан тест ба мини model checker

F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)

- **Овог нэр:** ОВОГ НЭРЭЭ ЭНД БИЧНЭ ҮҮ
- **Оюутны код:** ОЮУТНЫ КОДОО ЭНД БИЧНЭ ҮҮ

Орчин:

```
$ java -version
openjdk version "21.0.13.1" 2026-11-17
OpenJDK Runtime Environment (build 21.0.13.1+2-1-24.04.1-Ubuntu)
OpenJDK 64-Bit Server VM (build 21.0.13.1+2-1-24.04.1-Ubuntu, mixed mode, sharing)
$ mvn -version
Apache Maven 3.9.11 (3e54c93a704957b63ee3494413a2b544fd3d825b)
Maven home: /opt/maven
Java version: 21.0.13.1, vendor: Ubuntu, runtime: /usr/lib/jvm/java-21-openjdk-amd64
Default locale: en_US, platform encoding: UTF-8
OS name: "linux", version: "6.18.44-fc-v1252", arch: "amd64", family: "unix"
```

## Хэсэг A: FSM (Mermaid)

Спецификаци: `src/main/java/mn/edu/must/sqat/GumballMachine.java`-ийн толгойн тайлбар.
Шошго нь `event [guard] / activity (буцаах утга)` хэлбэртэй.

```mermaid
stateDiagram-v2
    [*] --> IDLE : new GumballMachine(n) [n > 0]
    [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]

    IDLE --> READY : insertCoin / hasCoin=true (true)
    IDLE --> IDLE : ejectCoin / үл тоомсорлоно (false)
    IDLE --> IDLE : turnCrank / үл тоомсорлоно (false)
    IDLE --> IDLE : refill(n) [n > 0] / gumballs += n (true)

    READY --> READY : insertCoin / илүү зоосыг буцаана (false)
    READY --> IDLE : ejectCoin / зоос буцаана, hasCoin=false (true)
    READY --> IDLE : turnCrank [gumballs > 1] / бохь гаргана, hasCoin=false (true)
    READY --> SOLD_OUT : turnCrank [gumballs == 1] / бохь гаргана, hasCoin=false (true)
    READY --> READY : refill(n) [n > 0] / gumballs += n (true)

    SOLD_OUT --> SOLD_OUT : insertCoin / зоосыг шууд буцаана (false)
    SOLD_OUT --> SOLD_OUT : ejectCoin / үл тоомсорлоно (false)
    SOLD_OUT --> SOLD_OUT : turnCrank / үл тоомсорлоно (false)
    SOLD_OUT --> IDLE : refill(n) [n > 0] / gumballs += n (true)

    note right of SOLD_OUT
        refill(n) [n <= 0] — аль ч төлөвт
        өөрчлөлтгүй (false)
    end note
```

Шилжилтийн тоо: IDLE 4 + READY 5 + SOLD_OUT 4 = **13**, үүн дээр эхлэлийн **2**.
`refill(n <= 0)` нь бүх төлөвт өөрчлөлтгүй, `false` буцаана (тусдаа шилжилт гэж тоолоогүй).

## Хэсэг B: Шилжилтийн 100% хамралттай тестүүд

Тест файл: `src/test/java/mn/edu/must/sqat/GumballMachineTest.java` — шилжилт бүрд тусдаа нэг тест.

| № | Эх төлөв | Event | Guard | Очих төлөв | Тестийн нэр |
|---|---|---|---|---|---|
| 0a | [*] | new GumballMachine(n) | n > 0 | IDLE | `t00a_init_positive_toIdle` |
| 0b | [*] | new GumballMachine(n) | n == 0 | SOLD_OUT | `t00b_init_zero_toSoldOut` |
| 1 | IDLE | insertCoin | — | READY | `t01_idle_insertCoin_toReady` |
| 2 | IDLE | ejectCoin | — | IDLE (false) | `t02_idle_ejectCoin_ignored` |
| 3 | IDLE | turnCrank | — | IDLE (false) | `t03_idle_turnCrank_ignored` |
| 4 | IDLE | refill(n) | n > 0 | IDLE | `t04_idle_refill_staysIdle` |
| 5 | READY | insertCoin | — | READY (false) | `t05_ready_insertCoin_ignored` |
| 6 | READY | ejectCoin | — | IDLE | `t06_ready_ejectCoin_toIdle` |
| 7 | READY | turnCrank | gumballs > 1 | IDLE | `t07_ready_turnCrank_manyLeft_toIdle` |
| 8 | READY | turnCrank | gumballs == 1 | SOLD_OUT | `t08_ready_turnCrank_lastOne_toSoldOut` |
| 9 | READY | refill(n) | n > 0 | READY | `t09_ready_refill_staysReady` |
| 10 | SOLD_OUT | insertCoin | — | SOLD_OUT (false) | `t10_soldOut_insertCoin_rejected` |
| 11 | SOLD_OUT | ejectCoin | — | SOLD_OUT (false) | `t11_soldOut_ejectCoin_ignored` |
| 12 | SOLD_OUT | turnCrank | — | SOLD_OUT (false) | `t12_soldOut_turnCrank_ignored` |
| 13 | SOLD_OUT | refill(n) | n > 0 | IDLE | `t13_soldOut_refill_toIdle` |
| — | дурын | refill(n) | n <= 0 | өөрчлөлтгүй (false) | `t14_any_refillNonPositive_noChange` |

Үр дүн (`results/mvn-test-B.txt`): **Tests run: 16, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**
(13 шилжилт + эхлэлийн 2 + `refill(n<=0)` 1 = 16).

**Юу батлав / юу баталж чадахгүй вэ.** Бүх тест ногоон гарсан нь загварын 13 шилжилт (+2 эхлэл)
бүрийг нэг удаа гүйцэтгэхэд очих төлөв, буцаах утга, үлдэгдэл/dispensed нь спецификацитай таарч
байгааг баталж байна. Гэхдээ тест бүр зөвхөн өөрийн assert хийсэн талбаруудыг, нэг алхамын дараа
л шалгадаг тул assert хийгээгүй талбар (жишээ нь `hasCoin`) буруу утгатай үлдэх, эсвэл
хэд хэдэн шилжилтийн *дараалал*-ын дараа инвариант эвдрэхийг баталж чадахгүй.
Шилжилтийн хамралт 100% байх нь «алдаагүй» гэсэн үг биш — зөвхөн «шилжилт бүр нэг удаа
ажилласан» гэсэн үг.

## Хэсэг C: Мини bounded model checker

Checker: `src/test/java/mn/edu/must/sqat/ExplorerTest.java` (JUnit тест, `mvn test`-ээр ажиллана).
Event: `insertCoin, ejectCoin, turnCrank, refill(2)`; эхний бохь `{0, 1, 3}`; гүн 0→5 (iterative deepening).
Дараалал бүрийг шинэ машин дээр гүйцэтгээд I1–I3-ыг шалгана. Бүх угтвар (prefix) нь өөрөө
богино дараалал болж тусад нь шалгагддаг тул «дарааллын төгсгөлд шалгах» нь «алхам бүрд шалгах»-тай адил.

Гаралт (`results/checker-bug.txt`):

```
гүн 0: 1 дараалал x 3 эхлэл, зөрчилтэй 0
гүн 1: 4 дараалал x 3 эхлэл, зөрчилтэй 0
гүн 2: 16 дараалал x 3 эхлэл, зөрчилтэй 1
гүн 3: 64 дараалал x 3 эхлэл, зөрчилтэй 7
гүн 4: 256 дараалал x 3 эхлэл, зөрчилтэй 35
гүн 5: 1024 дараалал x 3 эхлэл, зөрчилтэй 153
Шалгасан нийт дараалал (гүн 0..5, 3 эхлэл): 4095
Үүнээс хоосон бус дараалал: 4092
Зөрчилтэй дараалал: 196
Хамгийн богино сөрөг жишээ: эхний бохь=1, дараалал=[insertCoin, turnCrank], гүн=2, зөрчил=[I3 (hasCoin <=> READY)], төлөв=SOLD_OUT, hasCoin=true, gumballs=0
...
[INFO] BUILD FAILURE
```

- Нийт **4095** дараалал шалгасан (хоосныг тоолохгүй бол 4092), үүнээс **196** нь инвариант зөрчсөн.
- **Хамгийн богино сөрөг жишээ:** `new GumballMachine(1)` → `insertCoin()` → `turnCrank()`.
  Үр дүнд `state == SOLD_OUT`, гэхдээ `hasCoin == true` → **I3** (`hasCoin <=> READY`) зөрчигдөнө.
  I1, I2 зөрчигдөөгүй.

**Яагаад Хэсэг B-гийн тестүүд үүнийг алдсан бэ?** Яг энэ шилжилтийг (№8, `READY --turnCrank [gumballs==1]--> SOLD_OUT`)
`t08_ready_turnCrank_lastOne_toSoldOut` тест гүйцэтгэсэн боловч зөвхөн төлөв, буцаах утга, gumballs, dispensed-ийг
assert хийсэн, `hasCoin`-ийг шалгаагүй. Иймээс шилжилтийн хамралт 100% байсан ч алдаа «харагдаагүй».
Checker нь тест бүрд assert бичихийн оронд **бүх төлөвт үргэлж үнэн байх ёстой инвариант**-ыг шалгадаг
учраас үүнийг автоматаар барьсан.

## Хэсэг D: Алдааг засах ба дахин баталгаажуулах

**Алдаа:** `turnCrank()` нь `READY` → `SOLD_OUT` (сүүлийн бохь) салбарт `hasCoin = false` хийхээ
«мартсан» — `hasCoin = false` зөвхөн `gumballs > 0` (→ IDLE) салбарт байсан. Иймээс SOLD_OUT төлөвт
`hasCoin == true` үлдэж I3 зөрчигдсөн.

**D1 — регресс тест (засварын өмнө УЛААН).** `GumballMachineTest`-д
`regression_init1_insertCoin_turnCrank_hasCoinFalseInSoldOut` нэмсэн
(`new GumballMachine(1)` → `insertCoin()` → `turnCrank()` → `assertFalse(hasCoin())`).
`results/mvn-test-regression-red.txt`: **Tests run: 17, Failures: 1** — `expected: <false> but was: <true>`, BUILD FAILURE.

**D2 — засвар** (src/main зөвхөн энэ commit-д өөрчлөгдсөн):

```diff
diff --git a/src/main/java/mn/edu/must/sqat/GumballMachine.java b/src/main/java/mn/edu/must/sqat/GumballMachine.java
index f43ac6d..e6beafe 100644
--- a/src/main/java/mn/edu/must/sqat/GumballMachine.java
+++ b/src/main/java/mn/edu/must/sqat/GumballMachine.java
@@ -61,6 +61,6 @@ public class GumballMachine {
         gumballs--;
         dispensed++;
+        hasCoin = false;            // зоос аль ч салбарт «зарцуулагдсан»
         if (gumballs > 0) {
-            hasCoin = false;
             state = State.IDLE;
         } else {
```

**Дахин баталгаажуулалт:**
- `results/checker-clean.txt`: шалгасан нийт дараалал **4095** (хоосон бус 4092), зөрчилтэй дараалал **0** — «гүн 5 хүртэл зөрчилгүй», BUILD SUCCESS.
- `results/mvn-test-final.txt`: **Tests run: 18, Failures: 0, Errors: 0** (GumballMachineTest 17 — регресс орно — + ExplorerTest 1), BUILD SUCCESS.
  Регресс тест улаанаас ногоон болсон.

**«Гүн 5-д зөрчилгүй» = алдаагүй гэсэн баталгаа мөн үү?** Үгүй. Энэ нь зөвхөн бидний сонгосон
хязгаарлагдмал орчинд — 5 хүртэлх урттай дараалал, эхний бохь {0, 1, 3}, `refill` зөвхөн 2-оор —
I1–I3 зөрчигдөөгүйг баталдаг; 6+ алхамтай, өөр эхний утгатай (жишээ нь маш том тоо, int overflow),
эсвэл `refill(n)`-ийн өөр n-тэй дарааллыг шалгаагүй. Мөн зөвхөн бичсэн 3 инвариантыг шалгадаг
тул тэдгээрээр илэрхийлэгдээгүй алдаа (жишээ нь `dispensed` буруу тоологдох) үлдэж болно.
Энэ машины төлөвийн орон зай жижиг тул гүн 5 нь практикт хангалттай итгэл өгнө, гэхдээ математик нотолгоо биш.

## Дүгнэлт

Загвараас тест гаргах (Хэсэг B) нь FSM-ийн шилжилт бүрийг системтэйгээр, 16 тусдаа тестээр хамарч,
шилжилт бүрийн хүлээгдэж буй үр дүнг (төлөв, буцаах утга, үлдэгдэл) баримтжуулсан — гэхдээ зөвхөн
бидний assert хийсэн талбаруудыг, зөвхөн нэг алхамын дараа шалгасан тул суулгасан алдааг алдсан.
Инвариант шалгалт (Хэсэг C) нь «юуг шалгах вэ»-г тест бүрт биш, бүх төлөвт үргэлж үнэн байх
I1–I3 гэсэн ерөнхий шинжээр тодорхойлж, 4095 дарааллыг автоматаар нэвтлэн хайснаар алдааг
хоёрхон алхамтай хамгийн богино сөрөг жишээгээр (`[insertCoin, turnCrank]`, эхний бохь=1) барьсан.
Хоёр арга нь бие биенээ нөхдөг: сөрөг жишээг ердийн регресс тест болгосноор (D1) checker-ийн олсон
алдаа ирээдүйд дахин гарахаас хамгаална. Тест «энэ тохиолдолд зөв ажиллав» гэж хэлдэг бол
баталгаажуулалт «энэ хүрээний бүх тохиолдолд шинж хадгалагдав» гэж хэлдэг.
TLA+ (TLC model checker) шиг багаж энэ лабын Хэсэг C-г «том» болгодог: загварыг кодоос тусад нь
математик хэлээр бичиж, гүнийн хязгааргүйгээр хүрч болох БҮХ төлөвийг (давхардлыг арилгаж) нэвтлэн
хайж, инвариантыг бүх хүрэх төлөвт шалгаж, temporal (liveness) шинжүүдийг ч шалгадаг. Мөн
параметрүүдийг (бохь, refill-ийн n) илүү өргөн хүрээнд авч, сөрөг жишээг алхам бүрийн трассаар гаргаж өгдөг.
