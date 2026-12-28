package com.sanad.app.infrastructure.persistence.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class RecordDataMigration: Migration(4,5) {
    override fun migrate(db:SupportSQLiteDatabase) {
        val present=db.query("PRAGMA table_info(`Record`)").use { cursor ->
            var found=false
            while(cursor.moveToNext())if(cursor.getString(cursor.getColumnIndexOrThrow("name"))=="record_data")found=true
            found
        }
        if(!present)db.execSQL("ALTER TABLE `Record` ADD COLUMN `record_data` TEXT NOT NULL DEFAULT '{}'")
    }
}
