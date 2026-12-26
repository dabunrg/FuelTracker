package kz.fueltracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Car::class, FuelEntry::class, ServiceRecord::class,
        MaintenancePlan::class, FuelPrice::class, PricePoint::class, CarSpec::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun carDao(): CarDao
    abstract fun fuelEntryDao(): FuelEntryDao
    abstract fun serviceDao(): ServiceDao
    abstract fun fuelPriceDao(): FuelPriceDao
    abstract fun carSpecDao(): CarSpecDao
}

/** 1-нұсқада бір ғана көлік болды. Ескі жазбалар жоғалмай, сол көлікке (id = 1) бекітіледі. */
object Migration1To2 : Migration(1, 2) {
    val STATEMENTS = listOf(
        "CREATE TABLE car_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
            "fuelType TEXT NOT NULL, odometerKm INTEGER NOT NULL, selected INTEGER NOT NULL)",
        "INSERT INTO car_new SELECT id, name, fuelType, odometerKm, 1 FROM car",
        "INSERT OR IGNORE INTO car_new VALUES (1, '', 'AI_95', 0, 1)",
        "CREATE TABLE maintenance_plans (carId INTEGER NOT NULL, type TEXT NOT NULL, enabled INTEGER NOT NULL, " +
            "intervalKm INTEGER NOT NULL, intervalMonths INTEGER NOT NULL, PRIMARY KEY(carId, type))",
        "INSERT INTO maintenance_plans SELECT id, 'OIL', 1, oilIntervalKm, oilIntervalMonths FROM car",
        "DROP TABLE car",
        "ALTER TABLE car_new RENAME TO car",
        "ALTER TABLE fuel_entries ADD COLUMN carId INTEGER NOT NULL DEFAULT 1",
        "ALTER TABLE service_records ADD COLUMN carId INTEGER NOT NULL DEFAULT 1",
        "CREATE TABLE price_history (fuelType TEXT NOT NULL, epochDay INTEGER NOT NULL, price REAL NOT NULL, " +
            "PRIMARY KEY(fuelType, epochDay))",
        "INSERT INTO price_history SELECT fuelType, savedAtMillis / 86400000, price FROM fuel_prices",
    )

    override fun migrate(db: SupportSQLiteDatabase) {
        STATEMENTS.forEach(db::execSQL)
    }
}

/** 3-нұсқада мотор көлемі мен май мөлшері қосылды. Бұрынғы кестелер өзгермейді. */
object Migration2To3 : Migration(2, 3) {
    const val STATEMENT = "CREATE TABLE car_specs (carId INTEGER NOT NULL, engineLiters REAL NOT NULL, " +
        "oilLiters REAL, PRIMARY KEY(carId))"

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(STATEMENT)
    }
}
