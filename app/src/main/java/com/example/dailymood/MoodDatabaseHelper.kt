package com.example.dailymood

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MoodDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "moods.db"
        private const val DATABASE_VERSION = 1
        const val TABLE_NAME = "mood_table"
        const val COLUMN_ID = "id"
        const val COLUMN_MOOD = "mood"
        const val COLUMN_NOTE = "note"
        const val COLUMN_DATE = "date"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = ("CREATE TABLE " + TABLE_NAME + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_MOOD + " TEXT,"
                + COLUMN_NOTE + " TEXT,"
                + COLUMN_DATE + " TEXT" + ")")
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    fun addMood(mood: MoodModel): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COLUMN_MOOD, mood.mood)
        values.put(COLUMN_NOTE, mood.note)
        values.put(COLUMN_DATE, mood.date)

        val id = db.insert(TABLE_NAME, null, values)
        db.close()
        return id
    }

    fun getAllMoods(): List<MoodModel> {
        val moodList = ArrayList<MoodModel>()
        val selectQuery = "SELECT * FROM $TABLE_NAME ORDER BY $COLUMN_ID DESC"
        val db = this.readableDatabase
        val cursor = db.rawQuery(selectQuery, null)

        if (cursor.moveToFirst()) {
            do {
                val idIndex = cursor.getColumnIndex(COLUMN_ID)
                val moodIndex = cursor.getColumnIndex(COLUMN_MOOD)
                val noteIndex = cursor.getColumnIndex(COLUMN_NOTE)
                val dateIndex = cursor.getColumnIndex(COLUMN_DATE)

                if (idIndex != -1 && moodIndex != -1 && noteIndex != -1 && dateIndex != -1) {
                    val id = cursor.getInt(idIndex)
                    val mood = cursor.getString(moodIndex)
                    val note = cursor.getString(noteIndex)
                    val date = cursor.getString(dateIndex)
                    val moodModel = MoodModel(id, mood, note, date)
                    moodList.add(moodModel)
                }
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return moodList
    }
}