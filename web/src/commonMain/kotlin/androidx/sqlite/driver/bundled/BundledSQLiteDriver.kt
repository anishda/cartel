package androidx.sqlite.driver.bundled

import androidx.sqlite.SQLiteConnection

expect class BundledSQLiteDriver() {
    fun open(path: String): SQLiteConnection
}
