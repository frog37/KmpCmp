package com.example.kmpcmp

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.sqljs.Database
import app.cash.sqldelight.driver.sqljs.JsSqlDriver
import app.cash.sqldelight.driver.sqljs.SqlJsStatic
import app.cash.sqldelight.driver.sqljs.initSqlJs
import kotlinx.browser.localStorage
import kotlinx.coroutines.await
import org.khronos.webgl.Int8Array
import org.khronos.webgl.Uint8Array
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class PersistedJsSqlDriver internal constructor(
    private val db: Database,
) : SqlDriver by JsSqlDriver(db) {

    @OptIn(ExperimentalEncodingApi::class)
    fun persist() {
        val exported = db.export()
        val bytes = Int8Array(exported.buffer).unsafeCast<ByteArray>()
        val base64 = Base64.encode(bytes)
        localStorage.setItem(DB_KEY, base64)
    }

    companion object {
        private const val DB_KEY = "kmpcmp_sqldelight_db"

        @OptIn(ExperimentalEncodingApi::class)
        suspend fun create(schema: SqlSchema): PersistedJsSqlDriver {
            val savedBase64 = localStorage.getItem(DB_KEY)
            val sqlJsPromise = initSqlJs.asDynamic()() as kotlin.js.Promise<SqlJsStatic>
            val sqlJs: SqlJsStatic = sqlJsPromise.await()
            val database: Database = if (savedBase64 != null) {
                val bytes = Base64.decode(savedBase64)
                val int8Array = bytes.unsafeCast<Int8Array>()
                val uint8Array = Uint8Array(int8Array.buffer)
                js("new sqlJs.Database(uint8Array)").unsafeCast<Database>()
            } else {
                js("new sqlJs.Database()").unsafeCast<Database>()
            }
            val driver = PersistedJsSqlDriver(database)
            if (savedBase64 == null) {
                schema.create(driver)
            }
            return driver
        }
    }
}
