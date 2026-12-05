package com.capycdr678.expensetracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.capycdr678.expensetracker.data.models.Budget
import com.capycdr678.expensetracker.data.models.Category
import com.capycdr678.expensetracker.data.models.Expense
import com.capycdr678.expensetracker.data.models.Subcategory
import com.capycdr678.expensetracker.data.models.Tag
import java.util.Calendar

@Database(
    entities = [Expense::class, Category::class, Budget::class, Tag::class, Subcategory::class],
    version = 9,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun subcategoryDao(): SubcategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun tagDao(): TagDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_date` ON `expenses` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_tag` ON `expenses` (`tag`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tags_year_month` ON `tags` (`year`, `month`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_year_month` ON `budgets` (`year`, `month`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_monthYear` ON `budgets` (`monthYear`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `subcategories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `categoryId` INTEGER NOT NULL, `name` TEXT NOT NULL, FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_subcategories_categoryId` ON `subcategories` (`categoryId`)")
                db.execSQL(
                    "ALTER TABLE `expenses` ADD COLUMN `subcategoryId` INTEGER DEFAULT NULL REFERENCES `subcategories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_subcategoryId` ON `expenses` (`subcategoryId`)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE categories SET name = 'Subscription' WHERE LOWER(TRIM(name)) = 'subscriptions'")
                db.execSQL("UPDATE categories SET name = 'Recharge' WHERE LOWER(TRIM(name)) = 'recharge & bills'")
                db.execSQL("UPDATE categories SET name = 'Tea/Coffee' WHERE LOWER(TRIM(name)) = 'coffee'")

                db.execSQL(
                    "DELETE FROM categories WHERE LOWER(TRIM(name)) IN ('movies & entertainment', 'fuel', 'home') " +
                        "AND NOT EXISTS (SELECT 1 FROM expenses WHERE expenses.categoryId = categories.id)"
                )

                db.execSQL(
                    "DELETE FROM subcategories WHERE NOT EXISTS (SELECT 1 FROM expenses WHERE expenses.subcategoryId = subcategories.id)"
                )

                val targets = listOf(
                    Triple("Food", 4283125616L, "food"),
                    Triple("Grocery", 4279983648L, "grocery"),
                    Triple("Snack", 4293881088L, "snack"),
                    Triple("Beverage", 4278221163L, "beverage"),
                    Triple("Transport", 4280191205L, "bus"),
                    Triple("Tech & Electronics", 4279860688L, "tech"),
                    Triple("Subscription", 4285806292L, "subscription"),
                    Triple("Recharge", 4294938647L, "recharge"),
                    Triple("Bills", 4278351805L, "bills"),
                    Triple("Tea/Coffee", 4286267727L, "coffee"),
                    Triple("Miscellaneous", 4284513675L, "default"),
                    Triple("Shopping", 4293467747L, "shopping"),
                    Triple("Health", 4292150371L, "health"),
                )
                for ((name, color, iconName) in targets) {
                    db.execSQL(
                        "INSERT INTO categories (name, color, iconName) " +
                            "SELECT ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(TRIM(name)) = LOWER(?))",
                        arrayOf<Any>(name, color, iconName, name)
                    )
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_database"
                )
                    .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.beginTransaction()
                            try {
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Food', 4283125616, 'food')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Grocery', 4279983648, 'grocery')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Snack', 4293881088, 'snack')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Beverage', 4278221163, 'beverage')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Transport', 4280191205, 'bus')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Tech & Electronics', 4279860688, 'tech')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Subscription', 4285806292, 'subscription')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Recharge', 4294938647, 'recharge')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Bills', 4278351805, 'bills')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Tea/Coffee', 4286267727, 'coffee')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Miscellaneous', 4284513675, 'default')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Shopping', 4293467747, 'shopping')")
                                db.execSQL("INSERT INTO categories (name, color, iconName) VALUES ('Health', 4292150371, 'health')")
                                val cal = Calendar.getInstance()
                                db.execSQL(
                                    "INSERT INTO tags (name, year, month, isIncludedInMonthlyTotal, budget) VALUES ('Daily', ?, ?, 1, 0.0)",
                                    arrayOf<Any>(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
                                )
                                db.setTransactionSuccessful()
                            } finally {
                                db.endTransaction()
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
