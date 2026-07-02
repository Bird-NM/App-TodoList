package com.example.apptodo_list.ui.notification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.apptodo_list.R
import com.example.apptodo_list.data.NotificationModel
import com.example.apptodo_list.databinding.ItemNotificationBinding
import java.text.SimpleDateFormat
import java.util.*

class NotificationAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_HEADER = 0
    private val TYPE_ITEM = 1
    private val items = mutableListOf<Any>()

    fun submitList(rawList: List<NotificationModel>) {
        items.clear()
        val sortedList = rawList.sortedByDescending { it.timestamp }
        val grouped = sortedList.groupBy {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it.timestamp))
        }

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val cal = Calendar.getInstance().apply { add(Calendar.DATE, -1) }
        val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)

        for ((date, notis) in grouped) {
            val headerTitle = when (date) {
                todayStr -> "Hôm nay"
                yesterdayStr -> "Hôm qua"
                else -> date
            }
            items.add(headerTitle)
            items.addAll(notis)
        }
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return if (items[position] is String) TYPE_HEADER else TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_HEADER) {
            val view = LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_1, parent, false)
            HeaderViewHolder(view)
        } else {
            val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ItemViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is HeaderViewHolder) {
            val dateText = items[position] as String
            holder.tvHeader.text = dateText
            holder.tvHeader.textSize = 16f
            holder.tvHeader.textStyleBold()
            holder.tvHeader.setPadding(45, 20, 10, 10)
        } else if (holder is ItemViewHolder) {
            val noti = items[position] as NotificationModel
            holder.binding.apply {

                // phân biệt task
                if (!noti.groupId.isNullOrBlank() && noti.groupId != "null") {
                    // có nhóm
                    val memberName = if (!noti.assignedToName.isNullOrEmpty()) noti.assignedToName else "Chưa phân công"
                    tvNotiTitle.text = "[👥 Nhóm: ${noti.groupName}] - 👤 Phân công: $memberName"
                } else {
                    // cá nhân
                    tvNotiTitle.text = "[📌 Cá nhân] - Tự làm"
                }

                // ndung chi tiết của task
                tvNotiMessage.text = noti.message

                // Định dạng hiển thị giờ
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                tvNotiTime.text = timeFormat.format(Date(noti.timestamp))
            }
        }
    }
    override fun getItemCount(): Int = items.size

    class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvHeader: TextView = view.findViewById(android.R.id.text1)
    }

    class ItemViewHolder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)

    private fun TextView.textStyleBold() {
        this.paint.isFakeBoldText = true
    }
}