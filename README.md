# Fuel Tracker: отын шығыны мен көлік ТО трекері

Android қосымшасы (4-топ, 5-тақырып). Интерфейс қазақша, телефон тілі орысша болса орысша ашылады.

## Мүмкіндіктер

| ТЗ талабы | Қайда іске асырылған |
| --- | --- |
| Құю мен жүрілген жолды Room-да есепке алу | `data/local`, `FuelScreen` |
| Орташа шығын | `domain/ConsumptionCalculator` («толық бактан толық бакқа» әдісі) |
| Өзекті бағаны жүктеу | `data/remote`, `PriceRepository`, `PriceSyncWorker` |
| Май ауыстыруды еске салу | `MaintenanceEvaluator`, `MaintenanceWorker`, `MaintenanceNotifier` |
| Қосымша: басқа ТО түрлері, өз аралығымен | `MaintenancePlan`, `ServiceScreen` |
| Қосымша: бірнеше көлік | `CarRepository`, `DashboardScreen` |
| Қосымша: 27 көліктен тұратын тізім, мотор көлеміне қарай май мөлшері | `CarCatalog`, `OilVolume`, `OilCard` |
| Қосымша: айлық шығын, отын шығыны мен баға графиктері | `MonthlyExpenses`, `Charts` |
| Offline-first | Экран тек Room-ды бақылайды, желі Room-ды жаңартады |

## Іске қосу

1. Android Studio → **Open** → осы буманы таңдаңыз да, Gradle Sync аяқталғанын күтіңіз (интернет керек).
2. Эмуляторды не телефонды (Android 8.0+) таңдап, **Run** басыңыз.
3. Sync кезінде Java нұсқасы туралы қате шықса: Settings → Build Tools → Gradle → Gradle JDK → 17 немесе 21.

Studio AGP-ді жаңартуды ұсынса, алдымен қазіргі нұсқамен жинап көріңіз.

```
./gradlew testDebugUnitTest     # unit-тесттер
./gradlew assembleDebug         # APK: app/build/outputs/apk/debug/
```

GitHub-қа push жасаған сайын `.github/workflows/android.yml` тесттерді өткізіп, APK жинайды:
репозиторий → **Actions** → соңғы іске қосу → **Artifacts**.

## Архитектура

```
Compose экраны → ViewModel (StateFlow) → Repository → Room (DAO)
                                                   ↘ Retrofit (тек баға)
WorkManager → Repository → хабарландыру
```

Стек: Kotlin, Jetpack Compose, Coroutines/Flow, Room, Retrofit, WorkManager, LeakCanary, JUnit.

Room базасы 3-нұсқада. `Migration1To2` және `Migration2To3` ескі жазбаларды сақтап өтеді.

Май мөлшері: сенімді дерек табылған модельге нақты литр, қалғанына көлем бойынша аралық көрсетіледі. Екеуін де көліктің өз нұсқаулығымен салыстыру керек.

API баға тарихын бермейді, сондықтан қосымша күніне бір бағадан өзі жинайды (`price_history`).

Баға дереккөзі: [OpenVan.camp](https://openvan.camp/en/developers), CC BY 4.0. Бұл ел бойынша орташа баға,
нақты ЖҚС-тағы баға өзгеше болуы мүмкін.
