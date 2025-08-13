package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.utils.BackupManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class BackupAdapter(
    private val backups: List<File>,
    private val onRestoreClick: (File) -> Unit,
    private val onShareClick: (File) -> Unit,
    private val onDeleteClick: (File) -> Unit,
    private val backupManager: BackupManager
) : RecyclerView.Adapter<BackupAdapter.BackupViewHolder>() {

    class BackupViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvFileName: TextView = itemView.findViewById(R.id.tv_backup_name)
        val tvFileDate: TextView = itemView.findViewById(R.id.tv_backup_date)
        val tvFileSize: TextView = itemView.findViewById(R.id.tv_backup_size)
        val btnRestore: ImageButton = itemView.findViewById(R.id.btn_restore)
        val btnShare: ImageButton = itemView.findViewById(R.id.btn_share)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BackupViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_backup, parent, false)
        return BackupViewHolder(view)
    }

    override fun onBindViewHolder(holder: BackupViewHolder, position: Int) {
        val backupFile = backups[position]
        
        // Extract date from filename or use last modified date
        val fileName = backupFile.name
        val displayName = if (fileName.startsWith("notediary_backup_")) {
            val dateStr = fileName.removePrefix("notediary_backup_").removeSuffix(".json")
            try {
                val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).parse(dateStr)
                SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault()).format(date ?: Date())
            } catch (e: Exception) {
                SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault()).format(Date(backupFile.lastModified()))
            }
        } else {
            fileName
        }
        
        holder.tvFileName.text = displayName
        holder.tvFileDate.text = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault()).format(Date(backupFile.lastModified()))
        holder.tvFileSize.text = backupManager.getBackupFileSize(backupFile)
        
        holder.btnRestore.setOnClickListener {
            onRestoreClick(backupFile)
        }
        
        holder.btnShare.setOnClickListener {
            onShareClick(backupFile)
        }
        
        holder.btnDelete.setOnClickListener {
            onDeleteClick(backupFile)
        }
        
        holder.itemView.setOnClickListener {
            onRestoreClick(backupFile)
        }
    }

    override fun getItemCount(): Int = backups.size
}
