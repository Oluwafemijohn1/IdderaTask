package com.idderatask.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.idderatask.db.HydrateDatabase

actual class DatabaseDriverFactory(
    private val context: Context,
) {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = HydrateDatabase.Schema,
            context = context,
            name = "hydrate.db",
        )
    }
}
