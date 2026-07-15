package com.DefectTrack.defectpda.domain.usecase.auth

import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.model.User
import com.DefectTrack.defectpda.domain.repository.AuthRepository

class LoginUseCase(private val repo: AuthRepository) {
    suspend operator fun invoke(employeeId: String, password: String): Resource<User> {
        if (employeeId.isBlank()) return Resource.Error("请输入工号")
        if (password.isBlank()) return Resource.Error("请输入密码")
        return repo.login(employeeId.trim(), password)
    }
}

class LogoutUseCase(private val repo: AuthRepository) {
    suspend operator fun invoke() = repo.logout()
}
