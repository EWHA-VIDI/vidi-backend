package com.vidi.domain.youtube.repository

import com.vidi.domain.youtube.entity.Video
import org.springframework.data.jpa.repository.JpaRepository

interface VideoRepository : JpaRepository<Video, String>
