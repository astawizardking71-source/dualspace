package com.mohit.dualspace.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mohit.dualspace.R
import com.mohit.dualspace.util.CrossProfileHelper

class TargetAppAdapter(
    private val apps: List<TargetApp>
) : RecyclerView.Adapter<TargetAppAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.appNameText)
        val status: TextView = view.findViewById(R.id.statusText)
        val personalBtn: MaterialButton = view.findViewById(R.id.personalButton)
        val businessBtn: MaterialButton = view.findViewById(R.id.businessButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_target_app, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount() = apps.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = apps[position]
        val context = holder.itemView.context
        holder.name.text = app.displayName

        val installedPersonal = CrossProfileHelper.isInstalledInPersonalProfile(context, app.packageName)
        holder.status.text = if (installedPersonal) {
            context.getString(R.string.open_in_business)
        } else {
            context.getString(R.string.not_installed_in_business)
        }

        holder.personalBtn.isEnabled = installedPersonal
        holder.personalBtn.setOnClickListener {
            CrossProfileHelper.launchInPersonalProfile(context, app.packageName)
        }

        holder.businessBtn.setOnClickListener {
            val launched = CrossProfileHelper.launchInBusinessProfile(context, app.packageName)
            if (!launched) {
                CrossProfileHelper.openPlayStoreForBusinessProfile(context, app.packageName)
            }
        }
    }
}
