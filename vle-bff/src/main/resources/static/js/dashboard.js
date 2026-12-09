const roles = window.VLE_ROLES || [];
const isAdmin = roles.includes('quan_tri');
const isTeacher = roles.includes('giang_vien');
const isStudent = roles.includes('nguoi_hoc');
const el = (id) => document.getElementById(id);
const toast = (message, error=false) => { const t=el('toast'); t.textContent=message; t.style.background=error?'#9f3347':'#18243a'; t.classList.add('show'); setTimeout(()=>t.classList.remove('show'),3200); };

const getCsrfToken = () =>
    document.querySelector('meta[name="_csrf"]')?.getAttribute('content');

const getCsrfHeader = () =>
    document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content')
    || 'X-CSRF-TOKEN';

const request = async (url, options = {}) => {
    const method = (options.method || 'GET').toUpperCase();
    const headers = { ...(options.headers || {}) };

    // JSON requests
    if (
        options.body !== undefined &&
        !(options.body instanceof FormData)
    ) {
        headers['Content-Type'] = 'application/json';
    }

    // Send CSRF token for unsafe HTTP methods
    if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
        const token = getCsrfToken();

        if (!token) {
            throw new Error(
                'Không tìm thấy CSRF Token. Hãy tải lại trang VLE.'
            );
        }

        headers[getCsrfHeader()] = token;
    }

    const res = await fetch(url, {
        ...options,
        method,
        headers,
        credentials: 'same-origin'
    });

    const text = await res.text();

    let data;

    try {
        data = JSON.parse(text);
    } catch {
        data = text;
    }

    if (!res.ok) {
        throw new Error(
            typeof data === 'string'
                ? data
                : (data.message || data.error || `HTTP ${res.status}`)
        );
    }

    return data;
};

async function loadCourses(){ const container=el('courseList'); container.innerHTML='<div class="empty-state">Đang tải…</div>'; try{const courses=await request('/ui-api/courses'); el('courseCount').textContent=courses.length; if(!courses.length){container.innerHTML='<div class="empty-state">Chưa có khóa học hoặc tài khoản chưa được ghi danh.</div>';return;} container.innerHTML=courses.map(c=>`<article class="course-card"><span class="course-code">${esc(c.code)}</span><h3>${esc(c.name)}</h3><p>ID: ${esc(c.id)}</p><p>Giảng viên: ${esc(c.teacher_id||c.teacherId||'')}</p><div style="display:flex;gap:8px;margin-top:12px"><button class="btn btn-outline" onclick="showMaterials('${c.id}')">Học liệu</button><button class="btn btn-outline" onclick="showAssignments('${c.id}')">Bài tập</button></div></article>`).join('');}catch(e){container.innerHTML='<div class="empty-state">Không tải được khóa học. Kiểm tra course-service đang chạy ở cổng 8081.</div>';}}
function esc(s){return String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function restrictPanels(){ if(el('adminPanel')) el('adminPanel').style.display=isAdmin?'block':'none'; if(el('enrollPanel')) el('enrollPanel').style.display=isAdmin?'block':'none'; if(el('teacherPanel')) el('teacherPanel').style.display=isTeacher?'block':'none'; if(el('assignmentPanel')) el('assignmentPanel').style.display=isTeacher?'block':'none'; }
function openDetails(title, subtitle, html){ const box=el('detailsSection'); box.hidden=false; el('detailTitle').textContent=title; el('detailSubtitle').textContent=subtitle; el('detailContent').innerHTML=html; box.scrollIntoView({behavior:'smooth',block:'start'}); }
function closeDetails(){el('detailsSection').hidden=true;}
async function showMaterials(id){try{const rows=await request(`/ui-api/courses/${id}/materials`);const html=rows.length?`<div class="course-grid">${rows.map(x=>`<article class="course-card"><span class="course-code">${esc(x.type)}</span><h3>${esc(x.title||'Học liệu')}</h3>${x.type==='file'?`<a href="/ui-api/courses/${id}/materials/${x.id}/download">Tải tệp ↧</a>`:`<a href="${esc(x.url)}" target="_blank" rel="noopener">Mở học liệu ↗</a>`}</article>`).join('')}</div>`:'<div class="empty-state">Khóa học chưa có học liệu.</div>';openDetails('Học liệu khóa học',`Course ID: ${id}`,html);}catch(e){toast(e.message,true)}}
async function showAssignments(id){try{const rows=await request(`/ui-api/courses/${id}/assignments`);const cards=rows.map(x=>{const action=isStudent?`<form class="upload-form" onsubmit="uploadSubmission(event,'${x.id}')"><label>Tệp bài làm<input type="file" name="file" required></label><button class="btn btn-primary">Nộp bài</button></form>`:isTeacher?`<button class="btn btn-outline" onclick="viewSubmissions('${x.id}')">Xem bài nộp</button>`:'';return `<article class="course-card"><span class="course-code">BÀI TẬP</span><h3>${esc(x.title)}</h3><p>${esc(x.description||'')}</p><p>Hạn nộp: ${esc(x.due_at||'Không quy định')}</p><p>ID: ${esc(x.id)}</p>${action}</article>`}).join('');openDetails('Bài tập khóa học',`Course ID: ${id}`,rows.length?`<div class="course-grid">${cards}</div>`:'<div class="empty-state">Khóa học chưa có bài tập.</div>');}catch(e){toast(e.message,true)}}
async function uploadSubmission(event, assignmentId) {
    event.preventDefault();

    const form = event.currentTarget;
    const fileInput = form.querySelector('input[type="file"][name="file"]');
    const file = fileInput?.files?.[0];

    if (!file) {
        toast('Vui lòng chọn tệp bài làm trước khi nộp.', true);
        return;
    }

    // Keep the browser-generated multipart boundary. Do not set Content-Type manually.
    const formData = new FormData(form);
    const button = form.querySelector('button[type="submit"], button:not([type])');
    const originalButtonText = button?.textContent || 'Nộp bài';

    if (button) {
        button.disabled = true;
        button.textContent = 'Đang nộp...';
    }

    try {
        const result = await request(
            `/ui-api/assignments/${encodeURIComponent(assignmentId)}/submissions`,
            {
                method: 'POST',
                body: formData
            }
        );

        toast(`Nộp bài thành công: ${result.original_filename || file.name}`);
        form.reset();
    } catch (error) {
        toast(error.message || 'Không thể nộp bài. Vui lòng thử lại.', true);
    } finally {
        if (button) {
            button.disabled = false;
            button.textContent = originalButtonText;
        }
    }
}

async function viewSubmissions(id) {
    try {
        const rows = await request(
            `/ui-api/assignments/${id}/submissions`
        );

        const html = rows.length
            ? `
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Người học (sub)</th>
                            <th>Tên tệp</th>
                            <th>Dung lượng</th>
                            <th>Thời điểm nộp</th>
                            <th>Thao tác</th>
                        </tr>
                    </thead>

                    <tbody>
                        ${rows.map(x => `
                            <tr>
                                <td>${esc(x.student_id)}</td>
                                <td>${esc(x.original_filename)}</td>
                                <td>
                                    ${x.file_size < 1024
                                        ? x.file_size + ' B'
                                        : (x.file_size / 1024).toFixed(2) + ' KB'}
                                </td>
                                <td>${esc(x.submitted_at)}</td>
                                <td>
                                    <a class="btn btn-outline"
                                       href="/ui-api/submissions/${encodeURIComponent(x.id)}/download">
                                        Tải tệp ↧
                                    </a>
                                </td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            </div>
            `
            : '<div class="empty-state">Chưa có bài nộp.</div>';

        openDetails(
            'Danh sách bài nộp',
            `Assignment ID: ${id}`,
            html
        );

    } catch (e) {
        toast(e.message, true);
    }
}
function formJson(form){return Object.fromEntries(new FormData(form).entries())}
el('createCourseForm')?.addEventListener('submit',async e=>{e.preventDefault();try{await request('/ui-api/courses',{method:'POST',body:JSON.stringify(formJson(e.target))});e.target.reset();toast('Đã tạo khóa học');loadCourses()}catch(x){toast(x.message,true)}});
el('materialForm')?.addEventListener('submit',async e=>{e.preventDefault();try{const d=formJson(e.target);const id=d.courseId;delete d.courseId;await request(`/ui-api/courses/${id}/materials`,{method:'POST',body:JSON.stringify(d)});e.target.reset();toast('Đã thêm học liệu')}catch(x){toast(x.message,true)}});
el('materialFileForm')?.addEventListener('submit',async e=>{e.preventDefault();const form=e.target;const d=new FormData(form);const id=d.get('courseId');d.delete('courseId');try{await request(`/ui-api/courses/${id}/materials/upload`,{method:'POST',body:d});form.reset();toast('Đã tải tệp học liệu lên');}catch(x){toast(x.message,true)}});
el('enrollForm')?.addEventListener('submit',async e=>{e.preventDefault();try{const d=formJson(e.target);const id=d.courseId;delete d.courseId;await request(`/ui-api/courses/${id}/enrollments`,{method:'POST',body:JSON.stringify(d)});e.target.reset();toast('Đã ghi danh người học');loadCourses()}catch(x){toast(x.message,true)}});
el('assignmentForm')?.addEventListener('submit',async e=>{e.preventDefault();try{const d=formJson(e.target);const id=d.courseId;delete d.courseId;if(d.dueAt)d.dueAt=new Date(d.dueAt).toISOString();else delete d.dueAt;await request(`/ui-api/courses/${id}/assignments`,{method:'POST',body:JSON.stringify(d)});e.target.reset();toast('Đã tạo bài tập')}catch(x){toast(x.message,true)}});
restrictPanels(); loadCourses();
