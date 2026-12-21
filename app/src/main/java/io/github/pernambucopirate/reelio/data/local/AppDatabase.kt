// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.pernambucopirate.reelio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MovieEntity::class,
        WatchEntity::class,
        UserListEntity::class,
        ListItemEntity::class,
        ExternalRatingEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao

    companion object {
        /** v1 -> v2: tabela de notas do IMDb/Metacritic. Mantém todos os dados existentes. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `external_ratings` (`movieId` INTEGER NOT NULL, `imdbRating` REAL, `imdbVotes` INTEGER, `metascore` INTEGER, `rottenTomatoes` INTEGER, `awards` TEXT, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`movieId`))",
                )
            }
        }

        /** v2 -> v3: exibições sem data ("vi várias vezes, não lembro quando"). */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `watches` ADD COLUMN `dateUnknown` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `movies` ADD COLUMN `producers` TEXT NOT NULL DEFAULT '[]'")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "reelio.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
