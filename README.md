# Лаб 12 — Загварт суурилсан тест ба мини model checker

F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)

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
