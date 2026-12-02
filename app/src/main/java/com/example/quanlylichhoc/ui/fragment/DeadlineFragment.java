package com.example.quanlylichhoc.ui.fragment;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlylichhoc.R;
import com.example.quanlylichhoc.data.dao.AssignmentDao;
import com.example.quanlylichhoc.data.dao.ExamDao;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

/**
 * Tab "Deadline": 2 mục Bài tập / Lịch thi (màn hình 3 ở slide 9).
 *
 * <p>Đã có sẵn nút chuyển "Bài tập" / "Lịch thi" và nút + để thêm mới.</p>
 *
 * Phụ trách: Nguyễn Thế Vỹ
 */
public class DeadlineFragment extends Fragment {

    private RecyclerView rvItems;
    private AssignmentDao assignmentDao;
    private ExamDao examDao;

    /** true = đang xem Bài tập, false = đang xem Lịch thi. */
    private boolean showingAssignments = true;

    public DeadlineFragment() {
        super(R.layout.fragment_deadline);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        assignmentDao = new AssignmentDao(requireContext());
        examDao = new ExamDao(requireContext());

        rvItems = view.findViewById(R.id.rv_deadline_items);
        rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));

        MaterialButtonToggleGroup toggle = view.findViewById(R.id.toggle_deadline_type);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            showingAssignments = (checkedId == R.id.btn_tab_assignments);
            loadData();
        });

        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add_deadline);
        fabAdd.setOnClickListener(v -> {
            // TODO (Vỹ): showingAssignments ? mở form thêm bài tập : mở form thêm lịch thi
            //  (có thể dùng Dialog hoặc Activity mới trong ui.activity)
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        if (showingAssignments) {
            // TODO (Vỹ): assignmentAdapter.setData(assignmentDao.getAll());
            //  - checkbox đánh dấu xong: assignmentDao.setDone(id, checked) rồi loadData()
            //  - hiện "Còn X ngày" bằng cách so deadline với DateTimeUtils.now()
        } else {
            // TODO (Vỹ): examAdapter.setData(examDao.getUpcoming(DateTimeUtils.today()));
        }
    }
}
