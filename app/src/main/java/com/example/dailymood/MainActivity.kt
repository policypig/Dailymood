package com.example.dailymood

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: MoodDatabaseHelper
    private lateinit var moodAdapter: MoodAdapter
    private val moodList = mutableListOf<MoodModel>()

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyState: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = MoodDatabaseHelper(this)

        recyclerView = findViewById(R.id.recyclerView)
        tvEmptyState = findViewById(R.id.tvEmptyState)

        recyclerView.layoutManager = LinearLayoutManager(this)
        moodAdapter = MoodAdapter(moodList)
        recyclerView.adapter = moodAdapter

        // 优化点1：启动时在子线程加载数据，避免阻塞主线程
        loadMoodsInBackground()

        val fab: FloatingActionButton = findViewById(R.id.fabAdd)
        fab.setOnClickListener {
            showAddMoodDialog()
        }
    }

    // 优化点1的具体实现：使用 Thread 开启后台线程读取数据库
    private fun loadMoodsInBackground() {
        Thread {
            // 1. 在子线程进行耗时的数据库查询
            val moods = dbHelper.getAllMoods()
            
            // 2. 数据拿到后，切换回主线程（UI线程）更新界面
            runOnUiThread {
                moodList.clear()
                moodList.addAll(moods)
                moodAdapter.notifyDataSetChanged()
                updateEmptyState()
            }
        }.start()
    }

    private fun updateEmptyState() {
        if (moodList.isEmpty()) {
            recyclerView.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE
        }
    }

    private fun showAddMoodDialog() {
        val builder = AlertDialog.Builder(this)
        val inflater = layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_add_mood, null)
        builder.setView(dialogView)

        val btnDate: Button = dialogView.findViewById(R.id.btnDate)
        val radioGroupMood: RadioGroup = dialogView.findViewById(R.id.radioGroupMood)
        val etNote: EditText = dialogView.findViewById(R.id.etNote)

        // 默认显示今天日期
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        var selectedDate = dateFormat.format(calendar.time)
        btnDate.text = selectedDate

        // 日期选择逻辑
        btnDate.setOnClickListener {
            val datePickerDialog = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(Calendar.YEAR, year)
                    calendar.set(Calendar.MONTH, month)
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    selectedDate = dateFormat.format(calendar.time)
                    btnDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.show()
        }

        builder.setTitle("记录今天的心情")
        builder.setPositiveButton("保存", null)
        builder.setNegativeButton("取消") { dialog, _ -> dialog.cancel() }

        val dialog = builder.create()

        dialog.setOnShowListener {
            val positiveButton: Button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val selectedMoodId = radioGroupMood.checkedRadioButtonId
                val mood = when (selectedMoodId) {
                    R.id.rbHappy -> "\uD83D\uDE00 开心"
                    R.id.rbNeutral -> "\uD83D\uDE10 平淡"
                    R.id.rbSad -> "\uD83D\uDE22 难过"
                    else -> ""
                }
                val note = etNote.text.toString()

                if (mood.isNotEmpty()) {
                    val newMood = MoodModel(mood = mood, note = note, date = selectedDate)

                    // 优化点2：插入操作也放入子线程，并且仅做局部刷新
                    Thread {
                        val id = dbHelper.addMood(newMood)
                        
                        runOnUiThread {
                            // 创建带有正确 ID 的新对象
                            val savedMood = newMood.copy(id = id.toInt())
                            
                            // 直接插入到列表顶部（0位置），而不是重新读取整个数据库
                            moodList.add(0, savedMood)
                            
                            // 仅通知 RecyclerView 插入了第一条，性能最高
                            moodAdapter.notifyItemInserted(0)
                            
                            // 滚动到顶部，确保用户看到新的一条
                            recyclerView.scrollToPosition(0)
                            
                            updateEmptyState()
                            dialog.dismiss()
                        }
                    }.start()

                } else {
                    // 可以添加 Toast 提示
                }
            }
        }

        dialog.show()
    }
}