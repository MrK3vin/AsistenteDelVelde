package com.mrk3vin.asistentedelvelde

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.TextView
import java.util.Locale

class AppBatteryAdapter(
    private val context: Context,
    private val onOptimize: (AppBatteryUsage) -> Unit
) : BaseAdapter() {
    private var items: List<AppBatteryUsage> = emptyList()

    fun submitList(newItems: List<AppBatteryUsage>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): AppBatteryUsage = items[position]

    override fun getItemId(position: Int): Long = items[position].uid.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val holder = convertView?.tag as? ViewHolder ?: run {
            val view = LayoutInflater.from(context).inflate(R.layout.row_app_battery, parent, false)
            val viewHolder = ViewHolder(
                view,
                view.findViewById(R.id.appName),
                view.findViewById(R.id.appDetails),
                view.findViewById(R.id.optimizeButton)
            )
            view.tag = viewHolder
            viewHolder
        }
        val app = getItem(position)
        val consumption = String.format(Locale.getDefault(), "%.2f mAh", app.milliAmpHours)
        holder.name.text = app.label
        holder.details.text = context.getString(R.string.battery_row_details, consumption, app.uid)
        holder.optimize.setOnClickListener { onOptimize(app) }
        return holder.view
    }

    private class ViewHolder(
        val view: View,
        val name: TextView,
        val details: TextView,
        val optimize: Button
    )
}
