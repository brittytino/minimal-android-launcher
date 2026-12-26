package de.brittytino.android.launcher.ui.home

import android.graphics.Rect
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo

/** The apps which are available during a focus session. */
class FocusAppsAdapter(
    private val apps: List<AbstractDetailedAppInfo>,
    private val textColor: Int
) : RecyclerView.Adapter<FocusAppsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.list_apps_row_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        LayoutInflater.from(parent.context)
            .inflate(R.layout.list_apps_row_variant_text, parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = apps[position]
        holder.name.text = app.getCustomLabel(holder.itemView.context)
        holder.name.setTextColor(textColor)
        holder.itemView.setOnClickListener { view ->
            // Going through the action respects launch delays and work profiles.
            app.getAction().invoke(view.context, Rect().also(view::getGlobalVisibleRect))
        }
    }

    override fun getItemCount() = apps.size
}
