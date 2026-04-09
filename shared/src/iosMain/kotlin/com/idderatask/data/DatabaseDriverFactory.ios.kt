package com.idderatask.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.idderatask.db.HydrateDatabase

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        return NativeSqliteDriver(
            schema = HydrateDatabase.Schema,
            name = "hydrate.db",
        )
    }
}
