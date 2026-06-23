package com.sp.orderflow.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.sp.orderflow.R
import com.sp.orderflow.adapter.CustomerAdapter
import com.sp.orderflow.databinding.FragmentCustomersBinding
import com.sp.orderflow.model.Customer

class CustomersFragment : Fragment() {
    private var _binding: FragmentCustomersBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val customers = listOf(
            Customer("Rahul Sharma", "+91 88765 43210", "New Delhi", 5),
            Customer("Priya Singh", "+91 91234 56789", "Mumbai", 3),
            Customer("Amit Kumar", "+91 77654 32109", "Bangalore", 8),
            Customer("Sneha Gupta", "+91 99887 76655", "Pune", 2),
            Customer("Vikram Rathore", "+91 66554 43322", "Jaipur", 4),
            Customer("Anjali Verma", "+91 88990 01122", "Lucknow", 6)
        )

        binding.rvCustomers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = CustomerAdapter(customers) { customer ->
                findNavController().navigate(R.id.action_navigation_customers_to_supportFragment)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
