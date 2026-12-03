package com.example.finditcampus.data.model

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "STUDENT",
    val college: String = "Indian Institute of Technology (IIT) Bombay",
    val createdAt: Long = System.currentTimeMillis()
)

val PREDEFINED_COLLEGES = listOf(
    "Indian Institute of Technology (IIT) Bombay",
    "Indian Institute of Technology (IIT) Delhi",
    "Indian Institute of Technology (IIT) Madras",
    "Indian Institute of Technology (IIT) Kharagpur",
    "Indian Institute of Technology (IIT) Kanpur",
    "Indian Institute of Technology (IIT) Roorkee",
    "Indian Institute of Technology (IIT) Guwahati",
    "Indian Institute of Science (IISc) Bangalore",
    "University of Delhi (DU)",
    "Jawaharlal Nehru University (JNU), New Delhi",
    "Anna University, Chennai",
    "Banaras Hindu University (BHU), Varanasi",
    "University of Mumbai",
    "Savitribai Phule Pune University (SPPU)",
    "Manipal Academy of Higher Education (MAHE)",
    "Vellore Institute of Technology (VIT), Vellore",
    "Birla Institute of Technology and Science (BITS) Pilani",
    "Amity University",
    "SRM Institute of Science and Technology, Chennai",
    "Chandigarh University",
    "Panjab University, Chandigarh",
    "Jamia Millia Islamia, New Delhi",
    "Osmania University, Hyderabad",
    "University of Calcutta, Kolkata",
    "Jadavpur University, Kolkata",
    "Aligarh Muslim University (AMU)",
    "Christ University, Bengaluru",
    "Delhi Technological University (DTU)",
    "Netaji Subhas University of Technology (NSUT)",
    "National Institute of Technology (NIT) Trichy",
    "National Institute of Technology (NIT) Surathkal",
    "Other Indian University / Campus"
)
