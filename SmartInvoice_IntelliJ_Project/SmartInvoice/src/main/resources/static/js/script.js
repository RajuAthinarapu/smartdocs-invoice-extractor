// Small browser-side helpers only; all invoice business rules stay in Java.
const fileInput = document.getElementById('file');
if (fileInput) {
    fileInput.addEventListener('change', function () {
        const name = this.files && this.files.length ? this.files[0].name : 'PDF, PNG, JPG or TIFF · maximum 15 MB';
        document.getElementById('fileName').textContent = name;
    });
}
const uploadForm = document.getElementById('uploadForm');
if (uploadForm) {
    uploadForm.addEventListener('submit', function () {
        const button = document.getElementById('submitButton');
        button.disabled = true;
        button.textContent = 'Processing invoice…';
    });
}
