package com.salman.dompetku.ui.main

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment

class PlaceholderFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        TextView(requireContext()).apply {
            text = "${requireArguments().getString("title")} dibuat di tahap berikutnya"
            gravity = Gravity.CENTER
        }

    companion object {
        fun newInstance(title: String) =
            PlaceholderFragment().apply { arguments = bundleOf("title" to title) }
    }
}