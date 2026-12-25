package androidx.sqlite.driver.bundled

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import app.audioguide.web.Bridge
import app.audioguide.web.JsDatabase
import app.audioguide.web.JsStatement
import app.audioguide.web.WebFiles
import okio.Path.Companion.toPath
import org.khronos.webgl.toInt8Array

/** Ouvre en mémoire le fichier [open] lu dans [WebFiles]. Les écritures ne sont pas renvoyées vers le fichier. */
actual class BundledSQLiteDriver actual constructor() {
    actual fun open(path: String): SQLiteConnection {
        val bytes = WebFiles.fileSystem.read(path.toPath()) { readByteArray() }
        return Connection(Bridge.instance.openDatabase(bytes.toInt8Array()))
    }
}

private class Connection(private val db: JsDatabase) : SQLiteConnection {
    override fun prepare(sql: String): SQLiteStatement = Statement(db.prepare(sql))
    override fun close() = db.close()
}

private class Statement(private val s: JsStatement) : SQLiteStatement {
    override fun bindText(index: Int, value: String) = s.bindText(index, value)
    // Les entiers des packs (identifiants, compteurs) tiennent largement dans un Double.
    override fun bindLong(index: Int, value: Long) = s.bindNumber(index, value.toDouble())
    override fun bindDouble(index: Int, value: Double) = s.bindNumber(index, value)
    override fun bindNull(index: Int) = s.bindNull(index)
    override fun getText(index: Int): String = s.getText(index)
    override fun getLong(index: Int): Long = s.getNumber(index).toLong()
    override fun getDouble(index: Int): Double = s.getNumber(index)
    override fun isNull(index: Int): Boolean = s.isNull(index)
    override fun step(): Boolean = s.step()
    override fun close() = s.close()
}
