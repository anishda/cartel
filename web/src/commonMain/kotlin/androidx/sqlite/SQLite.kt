package androidx.sqlite

/**
 * Le strict nécessaire de l'API `androidx.sqlite` utilisée par :core, en version **bloquante**.
 * Sur le web, le vrai `androidx.sqlite` n'offre que `suspend prepare()/step()` (base dans un Web Worker) et
 * `sqlite-bundled` n'existe pas : l'adopter imposerait de rendre [app.audioguide.catalog.SqliteDb] suspendu partout.
 * Un pack pèse quelques Mo : on le charge en mémoire et sqlite-wasm s'y interroge sans attente.
 */
interface SQLiteConnection : AutoCloseable {
    fun prepare(sql: String): SQLiteStatement
}

interface SQLiteStatement : AutoCloseable {
    fun bindText(index: Int, value: String)
    fun bindLong(index: Int, value: Long)
    fun bindDouble(index: Int, value: Double)
    fun bindNull(index: Int)
    fun getText(index: Int): String
    fun getLong(index: Int): Long
    fun getDouble(index: Int): Double
    fun isNull(index: Int): Boolean
    fun step(): Boolean
}

fun SQLiteConnection.execSQL(sql: String) {
    val statement = prepare(sql)
    try {
        statement.step()
    } finally {
        statement.close()
    }
}
