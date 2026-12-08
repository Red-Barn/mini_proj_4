// 실패한 응답에서 사용자에게 보여 줄 문구를 꺼낸다
export async function readErrorMessage(response, fallback) {
    // 서버 내부 오류는 자세히 보여주지 않음
    if (response.status >= 500) return '서버에 문제가 발생했어요. 잠시 후 다시 시도해 주세요.'

    // 서버가 보낸 { status, message }가 있으면 그대로 사용
    const data = await response.json().catch(() => null)
    if (data?.message) return data.message

    // 본문이 없는 경우 (Spring Security가 막은 401, 403)
    if (response.status === 401) return '로그인이 필요합니다. 다시 로그인해 주세요.'
    if (response.status === 403) return '이 작업을 할 권한이 없습니다.'

    return fallback
}