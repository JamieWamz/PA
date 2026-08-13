package com.jamiewamz.pa.core.database

import android.content.Context
import androidx.room.Room
import com.jamiewamz.pa.core.security.DatabaseKeyManager
import net.zetetic.database.Logger
import net.zetetic.database.NoopTarget
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

object DatabaseFactory {
    fun create(context: Context): PaDatabase {
        System.loadLibrary("sqlcipher")
        Logger.setTarget(NoopTarget())

        val passphrase = DatabaseKeyManager(context).getOrCreatePassphrase()
        val factory = SupportOpenHelperFactory(passphrase)
        return Room.databaseBuilder(
            context.applicationContext,
            PaDatabase::class.java,
            "pa-encrypted.db",
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()
    }
}
