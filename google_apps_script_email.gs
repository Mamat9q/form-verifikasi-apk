function doPost(e) {
  try {
    var data = JSON.parse(e.postData.contents);
    var targetEmail = "matlailpajri1@gmail.com";
    var subject = "Data Verifikasi Baru - " + (data.nama || "Tanpa Nama");

    var mapsLink = "https://maps.google.com/?q=" + data.latitude + "," + data.longitude;
    var body =
      "Data Verifikasi Baru Diterima:\n\n" +
      "Nama Lengkap: " + data.nama + "\n" +
      "Nomor HP: " + data.phone + "\n" +
      "Email: " + data.email + "\n" +
      "Kontak Darurat: " + data.emergency_contact_name + " (" + data.emergency_contact_phone + ")\n" +
      "Koordinat GPS: " + data.latitude + ", " + data.longitude + "\n" +
      "Google Maps: " + mapsLink + "\n" +
      "Waktu GPS: " + data.gps_timestamp + "\n";

    var options = {};
    if (data.selfie_base64) {
      var decoded = Utilities.base64Decode(data.selfie_base64);
      var blob = Utilities.newBlob(decoded, "image/jpeg", "swafoto_" + Date.now() + ".jpg");
      options.attachments = [blob];
    }

    MailApp.sendEmail(targetEmail, subject, body, options);

    return ContentService
      .createTextOutput(JSON.stringify({ status: "ok", message: "Email terkirim" }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ status: "error", message: err.toString() }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}
