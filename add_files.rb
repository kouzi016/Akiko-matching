require 'xcodeproj'
project_path = 'Akiko-matching.xcodeproj'
project = Xcodeproj::Project.open(project_path)
target = project.targets.first

group = project.main_group.find_subpath('Akiko-matching/Views/Map', true)
group.set_source_tree('<group>')

Dir.glob('Akiko-matching/Views/Map/*.swift').each do |file|
  file_name = File.basename(file)
  unless group.files.find { |f| f.path == file_name }
    file_ref = group.new_file(file_name)
    target.add_file_references([file_ref])
    puts "Added #{file_name} to target."
  end
end

project.save
puts "Saved."
