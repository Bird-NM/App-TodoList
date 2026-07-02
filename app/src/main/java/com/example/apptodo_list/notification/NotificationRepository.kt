package com.example.apptodo_list.data

import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

object NotificationRepository {
    private val db = Firebase.firestore.collection("notifications")

    fun sendAndSaveNotification(
        groupId: String,
        groupName: String,
        taskId: String,
        taskTitle: String,
        assigneeId: List<String>,
        assignedToName: List<String>,
        leaderId: String
    ) {
        // Tối ưu chuỗi hiển thị tên bằng cách join các phần tử trong List lại thành chuỗi đọc được
        val namesDisplay = assignedToName.joinToString(", ")

        val msgForMember = "Task '$taskTitle' trong nhóm '$groupName' đã đến hạn hoàn thành!"
        val msgForLeader = "Task '$taskTitle' của $namesDisplay trong nhóm '$groupName' đã đến hạn!"

        // 1. DÙNG VÒNG LẶP: Lưu thông báo cho TỪNG người nhận task vào Firebase
        assigneeId.forEach { memberId ->
            val memberNotiRef = db.document()
            val memberNoti = NotificationModel(
                id = memberNotiRef.id,
                groupId = groupId,
                groupName = groupName,
                taskId = taskId,
                taskTitle = taskTitle,
                message = msgForMember,
                receiverId = memberId, // 🟢 ĐÃ SỬA: memberId tách ra từ vòng lặp là String, hoàn toàn hợp lệ!
                role = "MEMBER",
                assignedToName = assignedToName,
                assigneId = assigneeId
            )
            memberNotiRef.set(memberNoti)
        }

        // 2. Lưu thông báo cho Trưởng nhóm (Nếu trưởng nhóm không nằm trong danh sách người nhận task)
        if (leaderId.isNotBlank() && !assigneeId.contains(leaderId)) { // 🟢 ĐÃ SỬA: Kiểm tra leaderId có nằm trong List không
            val leaderNotiRef = db.document()
            val leaderNoti = NotificationModel(
                id = leaderNotiRef.id,
                groupId = groupId,
                groupName = groupName,
                taskId = taskId,
                taskTitle = taskTitle,
                message = msgForLeader,
                receiverId = leaderId, // leaderId là String, hợp lệ
                role = "LEADER",
                assignedToName = assignedToName,
                assigneId = assigneeId
            )
            leaderNotiRef.set(leaderNoti)
        }
    }
}