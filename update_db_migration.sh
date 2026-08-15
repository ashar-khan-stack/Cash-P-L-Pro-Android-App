sed -i 's/version = 1/version = 2/g' app/src/main/java/com/example/data/db/AppDatabase.kt
sed -i 's/import androidx.room.RoomDatabase/import androidx.room.RoomDatabase\nimport androidx.room.migration.Migration\nimport androidx.sqlite.db.SupportSQLiteDatabase/g' app/src/main/java/com/example/data/db/AppDatabase.kt
