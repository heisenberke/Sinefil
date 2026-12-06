package com.mustafaberkeeker.sinefil

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.DocumentSnapshot

class AdminUserAdapter(
    private val users: List<DocumentSnapshot>,
    private val onDeactivateClick: (DocumentSnapshot) -> Unit,
    private val onActivateClick: (DocumentSnapshot) -> Unit,
    private val onEditClick: (DocumentSnapshot) -> Unit,
    private val onDeleteClick: (DocumentSnapshot) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.UserViewHolder>() {

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        val fullName: TextView = view.findViewById(R.id.tvAdminUserName)
        val email: TextView = view.findViewById(R.id.tvAdminUserEmail)
        val role: TextView = view.findViewById(R.id.tvAdminUserRole)
        val status: TextView = view.findViewById(R.id.tvAdminUserStatus)

        val btnDeactivate: Button = view.findViewById(R.id.btnDeactivateUser)
        val btnActivate: Button = view.findViewById(R.id.btnActivateUser)
        val btnEdit: Button = view.findViewById(R.id.btnEditUser)
        val btnDelete: Button = view.findViewById(R.id.btnDeleteUser)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): UserViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_user, parent, false)

        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {

        val user = users[position]
        val role = user.getString("role")
        val isActive = user.getBoolean("isActive")

        holder.fullName.text =
            user.getString("fullName") ?: "İsimsiz kullanıcı"

        holder.email.text =
            user.getString("email") ?: "E-posta bulunamadı"

        holder.role.text = when (role) {
            "admin" -> "ROL: YÖNETİCİ"
            "user" -> "ROL: KULLANICI"
            else -> "ROL: BİLİNMİYOR"
        }

        val statusInfo = when (isActive) {
            true -> Pair("AKTİF", "#86EFAC")
            false -> Pair("PASİF", "#F87171")
            null -> Pair("BİLİNMİYOR", "#A1A1AA")
        }

        holder.status.text = statusInfo.first
        holder.status.setTextColor(Color.parseColor(statusInfo.second))

        val canManage = role == "user"
        val canDeactivate = canManage && isActive == true
        val canActivate = canManage && isActive == false

        holder.btnEdit.visibility =
            if (canManage) View.VISIBLE else View.GONE

        holder.btnDelete.visibility =
            if (canManage) View.VISIBLE else View.GONE

        holder.btnDeactivate.visibility =
            if (canDeactivate) View.VISIBLE else View.GONE

        holder.btnActivate.visibility =
            if (canActivate) View.VISIBLE else View.GONE

        holder.btnEdit.setOnClickListener {
            if (canManage) onEditClick(user)
        }

        holder.btnDelete.setOnClickListener {
            if (canManage) onDeleteClick(user)
        }

        holder.btnDeactivate.setOnClickListener {
            if (canDeactivate) onDeactivateClick(user)
        }

        holder.btnActivate.setOnClickListener {
            if (canActivate) onActivateClick(user)
        }
    }

    override fun getItemCount(): Int = users.size
}