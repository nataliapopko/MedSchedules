package com.example.medschedules.ui.main;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.R;
import com.example.medschedules.models.CourseUIModel;

import java.util.ArrayList;
import java.util.List;

public class CoursesAdapter extends RecyclerView.Adapter<CoursesAdapter.CourseViewHolder> {

    // Тепер ми працюємо з готовою моделлю для UI, де всі рядки вже сформовані
    private List<CourseUIModel> courses = new ArrayList<>();
    public interface OnCourseClickListener {
        void onCourseClick(int medId);
    }

    private OnCourseClickListener listener;


    public void setOnCourseClickListener(OnCourseClickListener listener) {
        this.listener = listener;
    }

    public void setCourses(List<CourseUIModel> courses) {
        this.courses = courses;
        notifyDataSetChanged();
    }

    @Override
    public CourseViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_course_card, parent, false);
        return new CourseViewHolder(v);
    }

    @Override
    public void onBindViewHolder(CourseViewHolder holder, int position) {
        CourseUIModel item = courses.get(position);


        holder.tvName.setText(item.name);
        holder.tvFreq.setText(item.frequency);
        holder.tvInfo.setText(item.additionalInfo);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCourseClick(item.id); // Використовуємо ID курсу
            }
        });
    }

    @Override
    public int getItemCount() {
        return courses.size();
    }

    static class CourseViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvFreq, tvInfo;
        CourseViewHolder(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvCourseMedName);
            tvFreq = v.findViewById(R.id.tvCourseFrequency);
            tvInfo = v.findViewById(R.id.tvCourseAdditionalInfo);
        }
    }
}